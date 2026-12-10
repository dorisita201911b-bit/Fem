package com.fem.firmas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.fem.firmas", "com.fem.common"})
public class FirmasServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FirmasServiceApplication.class, args);
    }
}
