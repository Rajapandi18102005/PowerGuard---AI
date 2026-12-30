package com.powerguard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class PowerGuardApplication {
    public static void main(String[] args) {
        SpringApplication.run(PowerGuardApplication.class, args);
    }
}
