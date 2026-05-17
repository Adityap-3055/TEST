package com.example.consumer.config;

import feign.Logger;
import feign.Request;
import feign.Retryer;
import feign.codec.ErrorDecoder;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CatalogFeignConfiguration {

  @Bean
  public Request.Options feignRequestOptions() {
    return new Request.Options(
        1,
        TimeUnit.SECONDS,
        2,
        TimeUnit.SECONDS,
        true
    );
  }

  @Bean
  public Retryer retryer() {
    return new Retryer.Default(200, 1000, 3);
  }

  @Bean
  public ErrorDecoder errorDecoder() {
    return new CatalogErrorDecoder();
  }

  @Bean
  public Logger.Level feignLoggerLevel() {
    return Logger.Level.BASIC;
  }
}

