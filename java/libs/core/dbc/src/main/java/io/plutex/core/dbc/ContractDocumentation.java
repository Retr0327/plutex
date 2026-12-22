package io.plutex.core.dbc;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * {@code ContractDocumentation} is an annotation to signal the annotated test class should generate
 * documentation for {@code require}, {@code ensure}, and {@code invariant}.
 *
 * @see ContractAfterAllExtension
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(ContractAfterAllExtension.class)
public @interface ContractDocumentation {}
