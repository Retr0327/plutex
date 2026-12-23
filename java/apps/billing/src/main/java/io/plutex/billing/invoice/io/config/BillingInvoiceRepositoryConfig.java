package io.plutex.billing.invoice.io.config;

import io.plutex.billing.common.io.config.BillingDomainEventMapperConfig;
import io.plutex.billing.invoice.adapter.out.persistence.jpa.InvoiceJpaRepository;
import io.plutex.billing.invoice.adapter.out.persistence.repository.InvoiceRepositoryPeer;
import io.plutex.billing.invoice.entity.Invoice;
import io.plutex.billing.invoice.entity.InvoiceId;
import io.plutex.billing.invoice.usecase.port.InvoiceMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.core.ddd.usecase.port.out.repository.impl.AggregateRootDataRepository;
import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxRepositoryPeer;
import io.plutex.integration.rdb.api.CreatedSerialIdHolder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BillingInvoiceRepositoryConfig {
  @Bean
  public InvoiceRepositoryPeer invoiceRepositoryPeer(
      InvoiceJpaRepository invoiceJpaRepository, CreatedSerialIdHolder createdSerialIdHolder) {
    return new InvoiceRepositoryPeer(invoiceJpaRepository, createdSerialIdHolder);
  }

  @Bean
  public Repository<Invoice, InvoiceId> invoiceRepository(
      InvoiceRepositoryPeer statePeer,
      OutboxRepositoryPeer.Factory factory,
      @Qualifier(BillingDomainEventMapperConfig.DOMAIN_EVENT_MAPPER_BEAN_NAME)
          DomainEventMapper domainEventMapper) {
    return AggregateRootDataRepository.create(
        factory.wrap(statePeer), new InvoiceMapper(domainEventMapper));
  }
}
