package io.plutex.integration.common.api.rest.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * {@code RequestEnumValidator} validates request values against the codes of selected enum
 * constants. Subclasses implement {@link #codeOf} to map each constant to its request code.
 *
 * <p>The constraint annotation must declare an {@code anyOf()} element that returns an array of
 * {@code E}. An empty array selects all constants in declaration order.
 *
 * @param <A> the constraint annotation type
 * @param <E> the enum type defining the request codes
 * @param <T> the request value type
 */
public abstract class RequestEnumValidator<A extends Annotation, E extends Enum<E>, T>
    implements ConstraintValidator<A, T> {
  private Set<T> accepted;
  private String acceptedText;

  protected abstract T codeOf(E constant);

  @Override
  public void initialize(A annotation) {
    Set<T> codes = new LinkedHashSet<>();
    for (E constant : selectedConstants(annotation)) {
      codes.add(codeOf(constant));
    }
    accepted = Collections.unmodifiableSet(codes);
    acceptedText = codes.toString();
  }

  @SuppressWarnings("unchecked")
  private E[] selectedConstants(A annotation) {
    Class<? extends Annotation> type = annotation.annotationType();
    try {
      Method anyOf = type.getMethod("anyOf");
      Class<?> enumType = anyOf.getReturnType().getComponentType();
      if (Objects.isNull(enumType) || !enumType.isEnum()) {
        throw new IllegalStateException(type.getName() + ".anyOf() must return an enum array");
      }

      E[] subset = (E[]) anyOf.invoke(annotation);
      return subset.length == 0 ? (E[]) enumType.getEnumConstants() : subset;
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("Cannot read " + type.getName() + ".anyOf()", e);
    }
  }

  @Override
  public boolean isValid(T value, ConstraintValidatorContext context) {
    if (Objects.isNull(value) || accepted.contains(value)) {
      return true;
    }

    String template = context.getDefaultConstraintMessageTemplate();
    if (template.contains("{accepted}")) {
      context.disableDefaultConstraintViolation();
      context
          .buildConstraintViolationWithTemplate(template.replace("{accepted}", acceptedText))
          .addConstraintViolation();
    }
    return false;
  }
}
