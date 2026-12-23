package io.plutex.billing.testing;

import io.plutex.integration.rdb.testing.api.reset.ResetDatabaseBeforeEach;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Tag("integration")
@SpringBootTest(
    classes = BillingTestConfig.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    properties = {
      "plutex.messaging.inbox.redelivery-delay=30s",
      "plutex.messaging.inbox.base-backoff=1s",
      "plutex.messaging.inbox.max-backoff=60s",
      "plutex.messaging.inbox.max-attempts=5",
      "plutex.messaging.inbox.max-error-length=4000"
    })
@ResetDatabaseBeforeEach
public @interface BillingUseCaseTest {}
