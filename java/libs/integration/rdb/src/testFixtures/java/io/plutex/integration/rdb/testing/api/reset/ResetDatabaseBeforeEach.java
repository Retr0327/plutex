package io.plutex.integration.rdb.testing.api.reset;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * {@code ResetDatabaseBeforeEach} is a marker annotation for resetting the test database before
 * each test method.
 *
 * <p>It can be applied directly to a test class or used as a meta-annotation on a composed test
 * annotation. The test execution listener invokes {@link DatabaseReset#reset()} before Spring
 * starts a test transaction or executes method-level {@code @Sql} scripts.
 */
@Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
public @interface ResetDatabaseBeforeEach {}
