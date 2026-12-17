package io.github.divyesh5981.catalog.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record CreateProductRequest(
    @NotNull
        @Pattern(
            regexp = "^[A-Z0-9-]{3,40}$",
            message = "must be 3 to 40 capital letters, digits or hyphens")
        String sku,
    @NotBlank @Size(max = 200) @ProductText String name,
    @NotNull @Size(max = 5_000) @ProductText String description,
    @NotNull @Valid PriceRequest price,
    @NotBlank String category) {}
