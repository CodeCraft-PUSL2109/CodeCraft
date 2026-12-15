package com.codecraft.ide;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class IdeServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdeServiceApplication.class, args);
    }
}
