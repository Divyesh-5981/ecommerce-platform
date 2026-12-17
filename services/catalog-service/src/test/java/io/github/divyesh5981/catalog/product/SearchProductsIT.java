package io.github.divyesh5981.catalog.product;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.catalog.category.CategoryService;
import io.github.divyesh5981.catalog.support.IntegrationTest;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
class SearchProductsIT {

  @Autowired private RestTestClient client;
  @Autowired private ProductRepository products;
  @Autowired private CategoryService categories;
  @Autowired private JdbcClient jdbc;

  @BeforeEach
  void startWithAFewProducts() {
    products.deleteAll();
    save("SHADE", "Paper shade", "Fits every desk lamp", "19.00", "home");
    save("LAMP", "Desk lamp", "Warm light for long evenings", "49.00", "home");
    save("BOOK", "The history of light", "From candles to LEDs", "19.00", "books");
    save("ROBOT", "Robot", "", "120.00", "toys");
  }

  @ParameterizedTest
  @CsvSource({
    "lamp, LAMP SHADE",
    "LAMPS, LAMP SHADE",
    "des la, LAMP SHADE",
    "light warm, LAMP",
    "robot, ROBOT",
    "bicycle, ''"
  })
  void findsWordsInAnyFormAndPutsTheBestMatchFirst(String typed, String found) {
    assertThat(skusOf("?q={q}", typed)).isEqualTo(words(found));
  }

  @ParameterizedTest
  @ValueSource(strings = {"lamp & | ! ( ) : *", "lamp'); DROP TABLE product; --", "lamp:*<->"})
  void treatsSignsAsSpacesAndNeverAsCommands(String typed) {
    list("?q={q}", typed).expectStatus().isOk();
    assertThat(products.count()).isEqualTo(4);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "&&&"})
  void showsEverythingWhenThereIsNoWord(String typed) {
    assertThat(skusOf("?q={q}", typed)).containsExactly("LAMP", "SHADE", "ROBOT", "BOOK");
  }

  @ParameterizedTest
  @CsvSource({
    "minPrice=19.01, LAMP ROBOT",
    "maxPrice=19, SHADE BOOK",
    "minPrice=19&maxPrice=49, LAMP SHADE BOOK",
    "minPrice=50&maxPrice=20, ''",
    "maxPrice=20&category=home&q=lamp, SHADE"
  })
  void filtersByPriceTogetherWithTheRest(String query, String found) {
    assertThat(skusOf("?" + query)).isEqualTo(words(found));
  }

  @ParameterizedTest
  @CsvSource({
    "NAME, LAMP SHADE ROBOT BOOK",
    "PRICE_LOW_FIRST, SHADE BOOK LAMP ROBOT",
    "PRICE_HIGH_FIRST, ROBOT LAMP BOOK SHADE",
    "NEWEST, ROBOT BOOK LAMP SHADE"
  })
  void putsProductsInTheOrderThatWasAskedFor(String order, String found) {
    assertThat(skusOf("?sort=" + order)).isEqualTo(words(found));
  }

  @Test
  void canPutFoundProductsInAnotherOrder() {
    assertThat(skusOf("?q=lamp&sort=PRICE_LOW_FIRST")).containsExactly("SHADE", "LAMP");
  }

  @Test
  void countsEverythingThatWasFoundAndNotOnlyThePage() {
    list("?q=lamp&size=1")
        .expectBody()
        .jsonPath("$.totalItems")
        .isEqualTo(2)
        .jsonPath("$.items.length()")
        .isEqualTo(1);
  }

  @ParameterizedTest
  @ValueSource(strings = {"?sort=RANDOM", "?minPrice=cheap", "?minPrice=-1"})
  void refusesAQuestionThatMakesNoSense(String query) {
    list(query).expectStatus().isBadRequest();
  }

  @Test
  void refusesASearchTextThatNobodyTypes() {
    list("?q={q}", "a".repeat(101))
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.errors[0].field")
        .isEqualTo("q");
  }

  @Test
  @Transactional
  void readsTheIndexInsteadOfEveryProduct() {
    // With a few rows, Postgres reads them all, because that is faster. The rollback removes these.
    jdbc.sql(
            """
            INSERT INTO product (id, sku, name, description, price_amount, price_currency, status,
                                 category_id, version, created_at, updated_at)
            SELECT uuidv7(), 'MANY-' || i, 'Chair ' || i, '', 1, 'USD', 'ACTIVE',
                   (SELECT id FROM category WHERE slug = 'home'), 0, now(), now()
            FROM generate_series(1, 3000) i
            """)
        .update();
    jdbc.sql("ANALYZE product").update();

    assertThat(
            jdbc.sql(
                    """
                    EXPLAIN SELECT id FROM product
                    WHERE status = 'ACTIVE'
                      AND product_text(name, description) @@ to_tsquery('english', 'lamp:*')
                    """)
                .query(String.class)
                .list())
        .anyMatch(line -> line.contains("ix_product_active_by_text"));
  }

  private ResponseSpec list(String query, Object... values) {
    return client.get().uri("/api/v1/products" + query, values).exchange();
  }

  private List<String> skusOf(String query, Object... values) {
    return list(query, values)
        .expectStatus()
        .isOk()
        .expectBody(Found.class)
        .returnResult()
        .getResponseBody()
        .items()
        .stream()
        .map(Found.Item::sku)
        .toList();
  }

  private void save(String sku, String name, String description, String price, String category) {
    Money money = new Money(new BigDecimal(price), Currency.getInstance("USD"));
    products.save(new Product(sku, name, description, money, categories.requireBySlug(category)));
  }

  private static List<String> words(String text) {
    return Arrays.stream(text.split(" ")).filter(word -> !word.isEmpty()).toList();
  }

  private record Found(List<Item> items) {

    private record Item(String sku) {}
  }
}
