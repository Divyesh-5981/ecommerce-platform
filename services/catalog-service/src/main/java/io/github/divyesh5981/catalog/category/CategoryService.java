package io.github.divyesh5981.catalog.category;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoryService {

  private final CategoryRepository categories;

  CategoryService(CategoryRepository categories) {
    this.categories = categories;
  }

  public Category requireBySlug(String slug) {
    return categories.findBySlug(slug).orElseThrow(UnknownCategoryException::new);
  }

  List<CategoryResponse> findAll() {
    return categories.findAllByOrderByName().stream().map(CategoryResponse::from).toList();
  }
}
