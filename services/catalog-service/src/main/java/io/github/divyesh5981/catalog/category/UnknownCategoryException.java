package io.github.divyesh5981.catalog.category;

import io.github.divyesh5981.catalog.error.CatalogException;
import io.github.divyesh5981.catalog.error.ErrorCode;

class UnknownCategoryException extends CatalogException {

  UnknownCategoryException() {
    super(ErrorCode.UNKNOWN_CATEGORY, "The category does not exist");
  }
}
