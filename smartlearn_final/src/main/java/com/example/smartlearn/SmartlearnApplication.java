package com.example.smartlearn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmartlearnApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartlearnApplication.class, args);
    }

}
