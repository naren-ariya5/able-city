package com.naren.ablecity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Able City — wheelchair-friendly city navigation.
 *
 * MVP is a single Spring Boot service, but the package layout
 * (auth / places / routing concerns separated under service + controller)
 * is designed so it can be split into microservices later:
 *   - auth-service    (security + UserAccount)
 *   - place-service   (Place + repositories)
 *   - routing-service (AccessibilityRouter + RouteEdge graph)
 */
@SpringBootApplication
public class AbleCityApplication {
    public static void main(String[] args) {
        SpringApplication.run(AbleCityApplication.class, args);
    }
}
