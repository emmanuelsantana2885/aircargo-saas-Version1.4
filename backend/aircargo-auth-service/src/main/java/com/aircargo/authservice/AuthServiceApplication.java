// Desarrollado por Emmanuel Santana Solano
package com.aircargo.authservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;

@SpringBootApplication(scanBasePackages = {"com.aircargo.authservice", "com.aircargo.common"})
@EntityScan(basePackages = {
        "com.aircargo.authservice.infrastructure.persistence.entity",
        "com.aircargo.common.entity"})
@EnableCaching
@EnableScheduling
@EnableRabbit
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
