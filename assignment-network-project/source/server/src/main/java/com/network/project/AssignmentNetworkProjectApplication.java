package com.network.project;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AssignmentNetworkProjectApplication {

    public static void main(String[] args) {
        SpringApplication.run(AssignmentNetworkProjectApplication.class, args);
    }
}
