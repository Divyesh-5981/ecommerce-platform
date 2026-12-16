package io.github.divyesh5981.catalog.product;

import org.springframework.dao.OptimisticLockingFailureException;

class OutdatedProductException extends OptimisticLockingFailureException {

  OutdatedProductException(long sent, long current) {
    super("Client sent version " + sent + " but the current version is " + current);
  }
}
