package io.plutex.billing.order.io.config;

import io.plutex.billing.order.adapter.out.persistence.jpa.OrderItemJpaRepository;
import io.plutex.billing.order.adapter.out.persistence.jpa.OrderJpaRepository;
import io.plutex.billing.order.usecase.port.out.OrderData;
import io.plutex.billing.order.usecase.port.out.OrderItemData;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration(proxyBeanMethods = false)
@EntityScan(basePackageClasses = {OrderData.class, OrderItemData.class})
@EnableJpaRepositories(
    basePackageClasses = {OrderJpaRepository.class, OrderItemJpaRepository.class})
public class BillingOrderJpaConfig {}
