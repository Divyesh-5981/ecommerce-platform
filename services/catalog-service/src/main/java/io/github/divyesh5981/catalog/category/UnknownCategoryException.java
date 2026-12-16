package io.github.divyesh5981.catalog.category;

import io.github.divyesh5981.catalog.CatalogErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class UnknownCategoryException extends ApiException {

  UnknownCategoryException() {
    super(CatalogErrorCode.UNKNOWN_CATEGORY, "The category does not exist");
  }
}
