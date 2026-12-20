package io.plutex.integration.rdb.testing.internal.reset;

import io.plutex.integration.rdb.testing.api.reset.DatabaseReset;
import io.plutex.integration.rdb.testing.api.reset.ResetDatabaseBeforeEach;
import org.springframework.test.context.TestContext;
import org.springframework.test.context.TestContextAnnotationUtils;
import org.springframework.test.context.support.AbstractTestExecutionListener;

final class DatabaseResetListener extends AbstractTestExecutionListener {
  @Override
  public int getOrder() {
    // Run before Spring starts a test transaction (4000) or executes @Sql scripts (5000).
    return 3500;
  }

  @Override
  public void beforeTestMethod(TestContext context) {
    boolean shouldReset =
        TestContextAnnotationUtils.hasAnnotation(
            context.getTestClass(), ResetDatabaseBeforeEach.class);
    if (shouldReset) {
      context.getApplicationContext().getBean(DatabaseReset.class).reset();
    }
  }
}
