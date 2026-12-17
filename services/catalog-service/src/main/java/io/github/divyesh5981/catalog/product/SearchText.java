package io.github.divyesh5981.catalog.product;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.jspecify.annotations.Nullable;

/**
 * What the customer typed, as a question to the full-text search of Postgres.
 *
 * @param question all words must be there, and each may go on, so "des la" finds "Desk lamp"
 */
record SearchText(String question) {

  // Signs such as & and ! are commands in a question, so they never get through.
  private static final Pattern BETWEEN_WORDS = Pattern.compile("[^\\p{L}\\p{N}]+");

  /** Without a single word, there is nothing to look for. */
  static @Nullable SearchText of(String typed) {
    String question =
        BETWEEN_WORDS
            .splitAsStream(typed)
            .filter(word -> !word.isEmpty())
            .map(word -> word + ":*")
            .collect(Collectors.joining(" & "));
    return question.isEmpty() ? null : new SearchText(question);
  }

  Predicate foundIn(Root<Product> product, CriteriaBuilder builder) {
    return builder.isTrue(
        ask("product_text(?, ?) @@ to_tsquery('english', ?)", Boolean.class, product, builder));
  }

  Order bestFirst(Root<Product> product, CriteriaBuilder builder) {
    return builder.desc(
        ask(
            "ts_rank(product_text(?, ?), to_tsquery('english', ?))",
            Double.class,
            product,
            builder));
  }

  private <T> Expression<T> ask(
      String sql, Class<T> answer, Root<Product> product, CriteriaBuilder builder) {
    return ((HibernateCriteriaBuilder) builder)
        .sql(
            sql,
            answer,
            product.get("name"),
            product.get("description"),
            builder.literal(question));
  }
}
