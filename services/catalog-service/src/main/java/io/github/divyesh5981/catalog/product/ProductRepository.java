package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.category.Category;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface ProductRepository extends JpaRepository<Product, UUID> {

  @EntityGraph(attributePaths = "category")
  Optional<Product> findByIdAndStatus(UUID id, ProductStatus status);

  @EntityGraph(attributePaths = "category")
  List<Product> findByStatusAndIdInOrderById(ProductStatus status, Set<UUID> ids);

  @EntityGraph(attributePaths = "category")
  Page<Product> findByStatus(ProductStatus status, Pageable pageable);

  @EntityGraph(attributePaths = "category")
  Page<Product> findByStatusAndCategory(ProductStatus status, Category category, Pageable pageable);
}
