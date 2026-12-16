package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.CatalogErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class DuplicateSkuException extends ApiException {

  DuplicateSkuException(Throwable cause) {
    super(CatalogErrorCode.DUPLICATE_SKU, "Another product already uses this SKU", cause);
  }
}
