package io.plutex.billing.testing;

import io.plutex.billing.order.io.config.BillingOrderJpaConfig;
import io.plutex.billing.order.io.config.BillingOrderMessagingConfig;
import io.plutex.billing.order.io.config.BillingOrderOutboundAdapterConfig;
import io.plutex.billing.order.io.config.BillingOrderRepositoryConfig;
import io.plutex.billing.order.io.config.BillingOrderUseCaseConfig;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.context.annotation.Import;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import({
  BillingOrderJpaConfig.class,
  BillingOrderMessagingConfig.class,
  BillingOrderOutboundAdapterConfig.class,
  BillingOrderRepositoryConfig.class,
  BillingOrderUseCaseConfig.class
})
public @interface WithOrder {}
