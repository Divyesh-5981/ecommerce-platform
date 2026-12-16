package io.github.divyesh5981.catalog.category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface CategoryRepository extends Repository<Category, UUID> {

  List<Category> findAllByOrderByName();

  Optional<Category> findBySlug(String slug);
}
