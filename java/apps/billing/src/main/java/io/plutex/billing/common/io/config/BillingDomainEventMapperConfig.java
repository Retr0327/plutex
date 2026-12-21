package io.plutex.billing.common.io.config;

import io.plutex.billing.invoice.entity.InvoiceEvents;
import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.core.ddd.model.DomainEventTypeMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BillingDomainEventMapperConfig {
  public static final String DOMAIN_EVENT_MAPPER_BEAN_NAME = "billingDomainEventMapper";

  @Bean(DOMAIN_EVENT_MAPPER_BEAN_NAME)
  public DomainEventMapper billingDomainEventMapper() {
    DomainEventTypeMapper typeMapper = DomainEventTypeMapper.create();
    List<DomainEventTypeMapper> domainEventMappers =
        List.of(OrderEvents.mapper(), InvoiceEvents.mapper());
    for (DomainEventTypeMapper mapper : domainEventMappers) {
      mapper.getMap().forEach(typeMapper::put);
    }
    return new DomainEventMapper(typeMapper);
  }
}
