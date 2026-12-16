package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.error.CatalogException;
import io.github.divyesh5981.catalog.error.ErrorCode;

class ProductNotFoundException extends CatalogException {

  ProductNotFoundException() {
    super(ErrorCode.PRODUCT_NOT_FOUND, "The product does not exist");
  }
}
