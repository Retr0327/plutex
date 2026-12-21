package io.plutex.audit.log.usecase.port.out;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "audit_log")
public class AuditLogData {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String tableId;

  @Column(nullable = false)
  private String tableName;

  @Column(columnDefinition = "longtext")
  private String oldFieldValue;

  @Column(columnDefinition = "longtext")
  private String newFieldValue;

  @Column(nullable = false)
  private String changedBy;

  @Column(nullable = false)
  private String action;

  @Column(nullable = false, updatable = false)
  private Long createdAt;

  public Long getId() {
    return id;
  }

  public String getTableId() {
    return tableId;
  }

  public String getTableName() {
    return tableName;
  }

  public String getOldFieldValue() {
    return oldFieldValue;
  }

  public String getNewFieldValue() {
    return newFieldValue;
  }

  public String getChangedBy() {
    return changedBy;
  }

  public String getAction() {
    return action;
  }

  public Long getCreatedAt() {
    return createdAt;
  }

  public AuditLogData setId(Long id) {
    this.id = id;
    return this;
  }

  public AuditLogData setTableId(String tableId) {
    this.tableId = tableId;
    return this;
  }

  public AuditLogData setTableName(String tableName) {
    this.tableName = tableName;
    return this;
  }

  public AuditLogData setOldFieldValue(String oldFieldValue) {
    this.oldFieldValue = oldFieldValue;
    return this;
  }

  public AuditLogData setNewFieldValue(String newFieldValue) {
    this.newFieldValue = newFieldValue;
    return this;
  }

  public AuditLogData setChangedBy(String changedBy) {
    this.changedBy = changedBy;
    return this;
  }

  public AuditLogData setAction(String action) {
    this.action = action;
    return this;
  }

  public AuditLogData setCreatedAt(Long createdAt) {
    this.createdAt = createdAt;
    return this;
  }
}
