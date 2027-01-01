package com.example.videogametriviaapi;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The secret key that protects adding, changing and deleting data.
 * It comes from the API_KEY environment variable (see application.properties).
 */
@ConfigurationProperties(prefix = "app")
public record ApiKeyProperties(String apiKey) {
}
