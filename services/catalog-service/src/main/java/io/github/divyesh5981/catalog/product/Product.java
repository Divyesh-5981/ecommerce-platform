package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.category.Category;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

@Entity
class Product {

  @Id
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private String sku;
  private String name;
  private String description;

  @Embedded
  @AttributeOverride(name = "amount", column = @Column(name = "price_amount"))
  @AttributeOverride(name = "currency", column = @Column(name = "price_currency"))
  private Money price;

  @Enumerated(EnumType.STRING)
  private ProductStatus status;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  private Category category;

  @Version private long version;
  @CreationTimestamp private Instant createdAt;
  @UpdateTimestamp private Instant updatedAt;

  protected Product() {}

  Product(String sku, String name, String description, Money price, Category category) {
    this.sku = sku;
    this.status = ProductStatus.ACTIVE;
    describe(name, description, price, category);
  }

  void describe(String name, String description, Money price, Category category) {
    this.name = name;
    this.description = description;
    this.price = price;
    this.category = category;
  }

  void archive() {
    status = ProductStatus.ARCHIVED;
  }

  UUID getId() {
    return id;
  }

  String getSku() {
    return sku;
  }

  String getName() {
    return name;
  }

  String getDescription() {
    return description;
  }

  Money getPrice() {
    return price;
  }

  Category getCategory() {
    return category;
  }

  long getVersion() {
    return version;
  }

  Instant getUpdatedAt() {
    return updatedAt;
  }
}
