package com.eventagent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EventAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventAgentApplication.class, args);
    }
}
