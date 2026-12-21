package io.plutex.audit.log.entity.query;

import io.plutex.core.ddd.cqrs.entity.query.ReadValue;

public record FieldChange(String oldValue, String newValue) implements ReadValue {}
