package com.sumpositive;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SumPositiveApplication {
    public static void main(String[] args) {
        SpringApplication.run(SumPositiveApplication.class, args);
    }
}
