package io.plutex.billing.order.entity;

import io.plutex.core.ddd.model.DateProvider;
import io.plutex.core.ddd.model.Specification;
import java.util.Objects;

public final class IsOrderUpdatableSpecification extends Specification<Order> {
  @Override
  public boolean isSatisfiedBy(Order candidate) {
    if (Objects.isNull(candidate)
        || Objects.isNull(candidate.getStatus())
        || Objects.isNull(candidate.getCreatedAt())) {
      return false;
    }

    boolean isOver10Minutes = candidate.getCreatedAt().isOver10Minutes(DateProvider.now());
    return !candidate.isCancelled() && !isOver10Minutes;
  }
}
