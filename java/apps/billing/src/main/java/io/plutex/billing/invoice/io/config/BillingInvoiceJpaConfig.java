package io.plutex.billing.invoice.io.config;

import io.plutex.billing.invoice.adapter.out.persistence.jpa.InvoiceJpaRepository;
import io.plutex.billing.invoice.usecase.port.out.InvoiceData;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration(proxyBeanMethods = false)
@EntityScan(basePackageClasses = InvoiceData.class)
@EnableJpaRepositories(basePackageClasses = InvoiceJpaRepository.class)
public class BillingInvoiceJpaConfig {}
