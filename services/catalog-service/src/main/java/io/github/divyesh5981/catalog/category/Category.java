package io.github.divyesh5981.catalog.category;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

@Entity
public class Category {

  @Id private UUID id;
  private String slug;
  private String name;

  protected Category() {}

  public String getSlug() {
    return slug;
  }

  public String getName() {
    return name;
  }
}
