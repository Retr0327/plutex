package io.plutex.billing.order.usecase.port.out;

import io.plutex.core.ddd.usecase.port.out.repository.impl.VersionedAggregateRootData;
import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxData;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class OrderData extends OutboxData<String> implements VersionedAggregateRootData<String> {
  @Id
  @Column(nullable = false, length = 36)
  private String id;

  @Column(nullable = false)
  private String customerName;

  @Column(nullable = false)
  private Integer status;

  @Column(nullable = false)
  private long version;

  @Column(nullable = false)
  private Long updatedAt;

  @Column(nullable = false, updatable = false)
  private Long createdAt;

  @OneToMany(cascade = CascadeType.REMOVE)
  @JoinColumn(name = "order_id", referencedColumnName = "id", insertable = false, updatable = false)
  private List<OrderItemData> items = new ArrayList<>();

  @Transient
  private List<OrderItemData> itemsToSave = List.of();

  @Transient
  private List<Long> removedItemIds = List.of();

  @Override
  public String getId() {
    return id;
  }

  public String getCustomerName() {
    return customerName;
  }

  public Integer getStatus() {
    return status;
  }

  @Override
  public long getVersion() {
    return version;
  }

  public Long getUpdatedAt() {
    return updatedAt;
  }

  public Long getCreatedAt() {
    return createdAt;
  }

  public List<OrderItemData> getItems() {
    return items;
  }

  public List<OrderItemData> getItemsToSave() {
    return itemsToSave;
  }

  public List<Long> getRemovedItemIds() {
    return removedItemIds;
  }

  public OrderData setId(String id) {
    this.id = id;
    return this;
  }

  public OrderData setCustomerName(String customerName) {
    this.customerName = customerName;
    return this;
  }

  public OrderData setStatus(Integer status) {
    this.status = status;
    return this;
  }

  @Override
  public OrderData setVersion(long version) {
    this.version = version;
    return this;
  }

  public OrderData setUpdatedAt(Long updatedAt) {
    this.updatedAt = updatedAt;
    return this;
  }

  public OrderData setCreatedAt(Long createdAt) {
    this.createdAt = createdAt;
    return this;
  }

  public OrderData setItems(List<OrderItemData> items) {
    this.items = items;
    return this;
  }

  public OrderData setItemsToSave(List<OrderItemData> items) {
    this.itemsToSave = List.copyOf(items);
    return this;
  }

  public OrderData setRemovedItemIds(List<Long> ids) {
    this.removedItemIds = List.copyOf(ids);
    return this;
  }
}
