package io.plutex.core.ddd.usecase.port.inout.domainevent;

import io.plutex.core.ddd.model.DomainEvent;

/**
 * {@code ExternalDomainEvent} is a marker interface for integration events. Each implementing type
 * forms part of a bounded context's published contract, and each instance communicates a domain
 * fact to consumers outside that context.
 */
public interface ExternalDomainEvent extends DomainEvent {}
