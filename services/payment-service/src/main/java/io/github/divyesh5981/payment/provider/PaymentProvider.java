package io.github.divyesh5981.payment.provider;

import static org.springframework.http.HttpStatus.PAYMENT_REQUIRED;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

import io.github.divyesh5981.payment.provider.ProviderClient.Charge;
import io.github.divyesh5981.payment.provider.ProviderClient.ChargeRequest;
import io.github.divyesh5981.support.http.ServiceCalls;
import io.github.divyesh5981.support.http.ServiceCallsFactory;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
public class PaymentProvider {

  private static final Set<HttpStatusCode> REFUSALS =
      Set.of(PAYMENT_REQUIRED, UNPROCESSABLE_CONTENT);

  private final ProviderClient client;
  private final ServiceCalls provider;

  PaymentProvider(ProviderClient client, ServiceCallsFactory calls) {
    this.client = client;
    this.provider = calls.to(ProviderClientConfiguration.PROVIDER);
  }

  /**
   * Takes the money at most once for each key, no matter how often this is called.
   *
   * @throws NoClearAnswerException if we cannot know whether the money was taken
   */
  public ChargeResult charge(UUID key, long smallestUnits, String currency, String paymentMethod) {
    var request = new ChargeRequest(smallestUnits, currency, paymentMethod);
    try {
      Charge charge = provider.ask(() -> client.charge(key, request), NoClearAnswerException::new);
      if (charge == null || charge.id() == null) {
        throw new NoClearAnswerException("The provider accepted the request but named no charge");
      }
      return new ChargeResult.Paid(charge.id());
    } catch (HttpClientErrorException answer) {
      if (REFUSALS.contains(answer.getStatusCode())) {
        return new ChargeResult.Refused();
      }
      throw new NoClearAnswerException(answer);
    }
  }
}
