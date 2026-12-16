package io.github.divyesh5981.catalog.category;

public record CategoryResponse(String slug, String name) {

  public static CategoryResponse from(Category category) {
    return new CategoryResponse(category.getSlug(), category.getName());
  }
}
