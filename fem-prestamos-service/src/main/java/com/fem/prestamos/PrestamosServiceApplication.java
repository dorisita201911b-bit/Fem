package com.fem.prestamos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.fem.prestamos", "com.fem.common"})
public class PrestamosServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PrestamosServiceApplication.class, args);
    }
}
