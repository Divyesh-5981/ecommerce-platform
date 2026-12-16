package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.CatalogErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class ProductNotFoundException extends ApiException {

  ProductNotFoundException() {
    super(CatalogErrorCode.PRODUCT_NOT_FOUND, "The product does not exist");
  }
}
