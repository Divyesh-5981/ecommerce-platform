package io.github.divyesh5981.cart.cart;

import io.github.divyesh5981.support.security.CustomerId;
import java.time.Duration;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

@Repository
class CartStore {

  static final int MAX_PRODUCTS = 50;
  static final Duration TIME_TO_LIVE = Duration.ofDays(30);

  private static final RedisScript<Boolean> SET_QUANTITY =
      RedisScript.of(new ClassPathResource("redis/set-quantity.lua"), Boolean.class);

  // Longer than the seven days Kafka keeps a message, so a repeat is always recognised.
  private static final Duration REMEMBER_ORDERS = Duration.ofDays(14);

  private static final RedisScript<Boolean> TAKE_OUT_ORDER =
      RedisScript.of(new ClassPathResource("redis/take-out-order.lua"), Boolean.class);

  private final StringRedisTemplate redis;
  private final HashOperations<String, String, String> hashes;

  CartStore(StringRedisTemplate redis) {
    this.redis = redis;
    this.hashes = redis.opsForHash();
  }

  SortedMap<UUID, Integer> quantities(CustomerId customer) {
    SortedMap<UUID, Integer> quantities = new TreeMap<>();
    hashes
        .entries(key(customer))
        .forEach((product, quantity) ->
            quantities.put(UUID.fromString(product), Integer.valueOf(quantity)));
    return quantities;
  }

  boolean contains(CustomerId customer, UUID product) {
    return hashes.hasKey(key(customer), product.toString());
  }

  /** Returns false, and changes nothing, if the cart has no room for another product. */
  boolean setQuantity(CustomerId customer, UUID product, int quantity) {
    return redis.execute(
        SET_QUANTITY,
        List.of(key(customer)),
        product.toString(),
        String.valueOf(quantity),
        String.valueOf(MAX_PRODUCTS),
        String.valueOf(TIME_TO_LIVE.toSeconds()));
  }

  void remove(CustomerId customer, UUID product) {
    hashes.delete(key(customer), product.toString());
  }

  /** Takes out what was bought and keeps the rest. Doing it twice for one order changes nothing. */
  void takeOut(OrderConfirmed order) {
    Stream<String> items =
        order.items().stream()
            .flatMap(
                item -> Stream.of(item.productId().toString(), String.valueOf(item.quantity())));
    redis.execute(
        TAKE_OUT_ORDER,
        List.of(key(new CustomerId(order.customerId())), "ordered:" + order.orderId()),
        Stream.concat(Stream.of(String.valueOf(REMEMBER_ORDERS.toSeconds())), items).toArray());
  }

  void clear(CustomerId customer) {
    redis.delete(key(customer));
  }

  private static String key(CustomerId customer) {
    return "cart:" + customer.value();
  }
}
