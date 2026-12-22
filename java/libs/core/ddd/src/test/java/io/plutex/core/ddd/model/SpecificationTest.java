package io.plutex.core.ddd.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class SpecificationTest {
  private final Specification<Integer> even = new IsEven();
  private final Specification<Number> positive = new IsPositive();

  @Test
  public void and_isSatisfiedOnlyWhenBothAreSatisfied() {
    var evenAndPositive = even.and(positive);
    assertTrue(evenAndPositive.isSatisfiedBy(2));
    assertFalse(evenAndPositive.isSatisfiedBy(-2));
    assertFalse(evenAndPositive.isSatisfiedBy(1));
    assertFalse(evenAndPositive.isSatisfiedBy(-1));
  }

  @Test
  public void or_isSatisfiedWhenEitherIsSatisfied() {
    var evenOrPositive = even.or(positive);
    assertTrue(evenOrPositive.isSatisfiedBy(2));
    assertTrue(evenOrPositive.isSatisfiedBy(-2));
    assertTrue(evenOrPositive.isSatisfiedBy(1));
    assertFalse(evenOrPositive.isSatisfiedBy(-1));
  }

  @Test
  public void not_invertsTheResult() {
    var odd = even.not();
    assertTrue(odd.isSatisfiedBy(1));
    assertFalse(odd.isSatisfiedBy(2));
  }

  @Test
  public void composition_letsTheLeftSideGuardTheRightSide() {
    var isNull = new IsNull();
    assertFalse(isNull.not().and(even).isSatisfiedBy(null));
    assertTrue(isNull.or(even).isSatisfiedBy(null));
  }

  @Test
  public void composition_rejectsNullBeforeEvaluation() {
    assertThrows(NullPointerException.class, () -> even.and(null));
    assertThrows(NullPointerException.class, () -> even.or(null));
  }

  private static class IsEven extends Specification<Integer> {
    @Override
    public boolean isSatisfiedBy(Integer candidate) {
      return candidate % 2 == 0;
    }
  }

  private static class IsPositive extends Specification<Number> {
    @Override
    public boolean isSatisfiedBy(Number candidate) {
      return candidate.doubleValue() > 0;
    }
  }

  private static class IsNull extends Specification<Integer> {
    @Override
    public boolean isSatisfiedBy(Integer candidate) {
      return candidate == null;
    }
  }
}
