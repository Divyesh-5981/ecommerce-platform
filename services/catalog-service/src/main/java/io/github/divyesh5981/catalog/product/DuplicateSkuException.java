package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.error.CatalogException;
import io.github.divyesh5981.catalog.error.ErrorCode;

class DuplicateSkuException extends CatalogException {

  DuplicateSkuException(Throwable cause) {
    super(ErrorCode.DUPLICATE_SKU, "Another product already uses this SKU", cause);
  }
}
