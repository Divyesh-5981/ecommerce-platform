package io.github.divyesh5981.catalog.product;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface ProductRepository
    extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {

  @EntityGraph(attributePaths = "category")
  Optional<Product> findByIdAndStatus(UUID id, ProductStatus status);

  @EntityGraph(attributePaths = "category")
  List<Product> findByStatusAndIdInOrderById(ProductStatus status, Set<UUID> ids);

  @Override
  @EntityGraph(attributePaths = "category")
  Page<Product> findAll(Specification<Product> filter, Pageable pageable);
}
