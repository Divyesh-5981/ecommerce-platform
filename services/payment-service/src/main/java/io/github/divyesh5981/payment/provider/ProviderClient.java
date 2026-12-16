package io.github.divyesh5981.payment.provider;

import java.util.UUID;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.PostExchange;

interface ProviderClient {

  @PostExchange("/v1/charges")
  Charge charge(@RequestHeader("Idempotency-Key") UUID key, @RequestBody ChargeRequest request);

  /** The amount is in the smallest unit: 4900 means 49.00 dollars, but 4900 yen. */
  record ChargeRequest(long amount, String currency, String paymentMethod) {}

  record Charge(String id) {}
}
