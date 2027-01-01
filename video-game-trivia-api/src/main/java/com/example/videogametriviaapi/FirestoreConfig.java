package com.example.videogametriviaapi;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
class FirestoreConfig {

    /**
     * Creates the one Firestore connection the app shares.
     *
     * Credentials, in order: FIREBASE_CREDENTIALS_BASE64 if set, otherwise the standard
     * Google lookup (GOOGLE_APPLICATION_CREDENTIALS file, or the hosting platform's own
     * identity). If FIRESTORE_EMULATOR_HOST is set, the client talks to the local emulator
     * and needs no credentials at all.
     */
    @Bean(destroyMethod = "close")
    Firestore firestore(FirebaseProperties properties) throws IOException {
        FirestoreOptions.Builder options = FirestoreOptions.newBuilder();

        if (StringUtils.hasText(properties.projectId())) {
            options.setProjectId(properties.projectId().trim());
        }
        if (StringUtils.hasText(properties.credentialsBase64())) {
            byte[] json = Base64.getDecoder().decode(properties.credentialsBase64().trim());
            options.setCredentials(GoogleCredentials.fromStream(new ByteArrayInputStream(json)));
        }
        return options.build().getService();
    }
}
