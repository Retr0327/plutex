package io.plutex.integration.common.internal.env;

import io.plutex.integration.common.api.env.Env;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
public class EnvConfig {
  @Bean
  public Env applicationProperties(Environment environment) {
    Env env =
        Binder.get(environment)
            .bind("plutex", Env.class)
            .orElseThrow(() -> new IllegalStateException("Missing required configuration: plutex"));
    env.validate();
    return env;
  }
}
