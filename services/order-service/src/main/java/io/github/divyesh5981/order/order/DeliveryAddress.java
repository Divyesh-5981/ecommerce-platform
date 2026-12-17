package io.github.divyesh5981.order.order;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * Stays in this service. Nobody else needs to know where a customer lives.
 *
 * @param postalCode some countries have none
 */
@Embeddable
record DeliveryAddress(
    @NotBlank @Size(max = 100) @Column(name = "delivery_recipient") String recipient,
    @NotBlank @Size(max = 200) @Column(name = "delivery_line1") String line1,
    @Size(max = 200) @Column(name = "delivery_line2") @Nullable String line2,
    @NotBlank @Size(max = 100) @Column(name = "delivery_city") String city,
    @Size(max = 100) @Column(name = "delivery_region") @Nullable String region,
    @Size(max = 20) @Column(name = "delivery_postal_code") @Nullable String postalCode,
    @NotNull
        @Pattern(regexp = "^[A-Z]{2}$", message = "must be a country code such as IN")
        @Column(name = "delivery_country")
        String country) {

  /** Keeps the address out of log files. */
  @Override
  public String toString() {
    return "an address in " + country;
  }
}
