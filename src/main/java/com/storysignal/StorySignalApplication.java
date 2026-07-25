package com.storysignal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class StorySignalApplication {

    public static void main(String[] args) {
        SpringApplication.run(StorySignalApplication.class, args);
    }
}
