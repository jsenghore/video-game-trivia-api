package com.example.videogametriviaapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class VideoGameTriviaApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(VideoGameTriviaApiApplication.class, args);
    }
}
