package com.piyushmangave.paymentservice_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class PaymentServiceBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceBackendApplication.class, args);
        System.out.println("Hello Project");
    }

}
