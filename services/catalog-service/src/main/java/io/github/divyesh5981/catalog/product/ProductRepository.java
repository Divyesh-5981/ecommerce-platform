package io.github.divyesh5981.catalog.product;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface ProductRepository extends JpaRepository<Product, UUID> {

  @EntityGraph(attributePaths = "category")
  Optional<Product> findByIdAndStatus(UUID id, ProductStatus status);
}
