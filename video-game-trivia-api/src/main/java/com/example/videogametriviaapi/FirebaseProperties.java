package com.example.videogametriviaapi;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Firebase settings, read from environment variables (see application.properties).
 * Both values are optional: on Google Cloud or with GOOGLE_APPLICATION_CREDENTIALS set,
 * the Firestore client finds its credentials by itself.
 */
@ConfigurationProperties(prefix = "firebase")
public record FirebaseProperties(String projectId, String credentialsBase64) {
}
