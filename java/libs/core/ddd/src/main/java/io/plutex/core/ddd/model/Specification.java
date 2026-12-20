package io.plutex.core.ddd.model;

import java.util.Objects;

/**
 * {@code Specification} represents a composable business rule following the Specification pattern
 * by Eric Evans and Martin Fowler, also described in Evans' <em>Domain-Driven Design</em> (Chapters
 * 9–10).
 *
 * @param <T> the candidate type
 * @see <a href="https://martinfowler.com/apsupp/spec.pdf">Specifications</a>
 */
public abstract class Specification<T> implements ValueObject {
  public abstract boolean isSatisfiedBy(T candidate);

  public Specification<T> and(Specification<? super T> other) {
    return new AndSpecification<>(this, Objects.requireNonNull(other));
  }

  public Specification<T> or(Specification<? super T> other) {
    return new OrSpecification<>(this, Objects.requireNonNull(other));
  }

  public Specification<T> not() {
    return new NotSpecification<>(this);
  }

  private static final class AndSpecification<T> extends Specification<T> {
    private final Specification<? super T> left;
    private final Specification<? super T> right;

    private AndSpecification(Specification<? super T> left, Specification<? super T> right) {
      this.left = left;
      this.right = right;
    }

    @Override
    public boolean isSatisfiedBy(T candidate) {
      return left.isSatisfiedBy(candidate) && right.isSatisfiedBy(candidate);
    }
  }

  private static final class OrSpecification<T> extends Specification<T> {
    private final Specification<? super T> left;
    private final Specification<? super T> right;

    private OrSpecification(Specification<? super T> left, Specification<? super T> right) {
      this.left = left;
      this.right = right;
    }

    @Override
    public boolean isSatisfiedBy(T candidate) {
      return left.isSatisfiedBy(candidate) || right.isSatisfiedBy(candidate);
    }
  }

  private static final class NotSpecification<T> extends Specification<T> {
    private final Specification<? super T> specification;

    private NotSpecification(Specification<? super T> specification) {
      this.specification = specification;
    }

    @Override
    public boolean isSatisfiedBy(T candidate) {
      return !specification.isSatisfiedBy(candidate);
    }
  }
}
