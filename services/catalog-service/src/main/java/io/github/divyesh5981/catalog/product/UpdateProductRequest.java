package io.github.divyesh5981.catalog.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The version is the one the client last read. It proves the client is not editing old data. */
record UpdateProductRequest(
    @NotNull Long version,
    @NotBlank @Size(max = 200) @ProductText String name,
    @NotNull @Size(max = 5_000) @ProductText String description,
    @NotNull @Valid PriceRequest price,
    @NotBlank String category) {}
