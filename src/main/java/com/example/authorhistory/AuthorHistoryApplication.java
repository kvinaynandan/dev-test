package com.example.authorhistory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AuthorHistoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthorHistoryApplication.class, args);
    }
}
