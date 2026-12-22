package io.plutex.billing.order.usecase.port.out;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_items")
public class OrderItemData {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "order_id", nullable = false, length = 36)
  private String orderId;

  @Column(nullable = false)
  private String productName;

  @Column(nullable = false)
  private Integer quantity;

  @Column(nullable = false)
  private Long unitPrice;

  @Column(nullable = false)
  private Long updatedAt;

  @Column(nullable = false, updatable = false)
  private Long createdAt;

  public Long getId() {
    return id;
  }

  public String getOrderId() {
    return orderId;
  }

  public String getProductName() {
    return productName;
  }

  public Integer getQuantity() {
    return quantity;
  }

  public Long getUnitPrice() {
    return unitPrice;
  }

  public Long getUpdatedAt() {
    return updatedAt;
  }

  public Long getCreatedAt() {
    return createdAt;
  }

  public OrderItemData setId(Long id) {
    this.id = id;
    return this;
  }

  public OrderItemData setOrderId(String orderId) {
    this.orderId = orderId;
    return this;
  }

  public OrderItemData setProductName(String productName) {
    this.productName = productName;
    return this;
  }

  public OrderItemData setQuantity(Integer quantity) {
    this.quantity = quantity;
    return this;
  }

  public OrderItemData setUnitPrice(Long unitPrice) {
    this.unitPrice = unitPrice;
    return this;
  }

  public OrderItemData setUpdatedAt(Long updatedAt) {
    this.updatedAt = updatedAt;
    return this;
  }

  public OrderItemData setCreatedAt(Long createdAt) {
    this.createdAt = createdAt;
    return this;
  }
}
