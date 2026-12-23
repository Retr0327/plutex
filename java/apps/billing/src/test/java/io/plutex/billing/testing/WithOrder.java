package io.plutex.billing.testing;

import io.plutex.billing.order.io.config.BillingOrderJpaConfig;
import io.plutex.billing.order.io.config.BillingOrderMessagingConfig;
import io.plutex.billing.order.io.config.BillingOrderOutboundAdapterInjection;
import io.plutex.billing.order.io.config.BillingOrderRepositoryInjection;
import io.plutex.billing.order.io.config.BillingOrderUseCaseInjection;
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
  BillingOrderOutboundAdapterInjection.class,
  BillingOrderRepositoryInjection.class,
  BillingOrderUseCaseInjection.class
})
public @interface WithOrder {}
