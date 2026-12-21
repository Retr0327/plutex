package io.plutex.audit.log.entity.query;

import io.plutex.core.ddd.cqrs.entity.query.ReadValue;

public record Table(String id, String name) implements ReadValue {}
