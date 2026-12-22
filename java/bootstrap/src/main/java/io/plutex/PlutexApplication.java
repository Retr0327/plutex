package io.plutex;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(proxyBeanMethods = false)
public class PlutexApplication {
  public static void main(String[] args) {
    SpringApplication.run(PlutexApplication.class, args);
  }
}
