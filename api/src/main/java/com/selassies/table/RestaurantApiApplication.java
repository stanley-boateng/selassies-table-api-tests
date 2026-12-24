package com.selassies.table;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the Selassie's Table booking API. */
@SpringBootApplication
public class RestaurantApiApplication {

    /** Starts the application with the given command-line arguments. */
    public static void main(String[] args) {
        SpringApplication.run(RestaurantApiApplication.class, args);
    }
}
