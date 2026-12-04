// Desarrollado por Emmanuel Santana Solano
package com.aircargo.mawbservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;

@SpringBootApplication(scanBasePackages = {"com.aircargo.mawbservice", "com.aircargo.common", "com.aircargo.feign.fallback"})
@EnableCaching
@EnableAsync
@EnableRabbit
@EnableFeignClients(basePackages = "com.aircargo.feign.client")
@EntityScan(basePackages = {
        "com.aircargo.mawbservice.infrastructure.persistence.entity",
        "com.aircargo.common.entity"})
public class MawbServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MawbServiceApplication.class, args);
    }
}