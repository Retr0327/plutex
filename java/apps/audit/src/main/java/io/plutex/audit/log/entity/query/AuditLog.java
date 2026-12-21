package io.plutex.audit.log.entity.query;

import io.plutex.core.ddd.cqrs.entity.query.ReadModel;
import java.time.Instant;
import java.util.Objects;

public final class AuditLog implements ReadModel {
  private Long id;
  private Table table;
  private String action;
  private FieldChange fieldChange;
  private String changedBy;
  private Instant createdAt;

  public boolean isPersisted() {
    return Objects.nonNull(id);
  }

  public Long getId() {
    return id;
  }

  public Table getTable() {
    return table;
  }

  public String getAction() {
    return action;
  }

  public FieldChange getFieldChange() {
    return fieldChange;
  }

  public String getChangedBy() {
    return changedBy;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public AuditLog setId(Long id) {
    this.id = id;
    return this;
  }

  public AuditLog setTable(Table table) {
    this.table = table;
    return this;
  }

  public AuditLog setAction(String action) {
    this.action = action;
    return this;
  }

  public AuditLog setFieldChange(FieldChange fieldChange) {
    this.fieldChange = fieldChange;
    return this;
  }

  public AuditLog setChangedBy(String changedBy) {
    this.changedBy = changedBy;
    return this;
  }

  public AuditLog setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
    return this;
  }
}
