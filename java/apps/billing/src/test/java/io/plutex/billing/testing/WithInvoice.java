package io.plutex.billing.testing;

import io.plutex.billing.invoice.io.config.BillingInvoiceJpaConfig;
import io.plutex.billing.invoice.io.config.BillingInvoiceMessagingConfig;
import io.plutex.billing.invoice.io.config.BillingInvoiceOutboundAdapterConfig;
import io.plutex.billing.invoice.io.config.BillingInvoiceRepositoryConfig;
import io.plutex.billing.invoice.io.config.BillingInvoiceUseCaseConfig;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.context.annotation.Import;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import({
  BillingInvoiceJpaConfig.class,
  BillingInvoiceMessagingConfig.class,
  BillingInvoiceOutboundAdapterConfig.class,
  BillingInvoiceRepositoryConfig.class,
  BillingInvoiceUseCaseConfig.class
})
public @interface WithInvoice {}
