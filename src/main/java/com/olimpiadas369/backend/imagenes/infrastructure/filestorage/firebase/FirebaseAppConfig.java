package com.olimpiadas369.backend.imagenes.infrastructure.filestorage.firebase;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.olimpiadas369.backend.imagenes.infrastructure.filestorage.FirebaseSettings;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.io.ByteArrayInputStream;
import java.util.Base64;

/**
 * Dormido desde el swap a Cloudinary (ver state/estado-imagenes.md) - no se borra porque
 * ADR-006 sigue "Aceptada" y su reemplazo definitivo es una decision humana, no de este commit.
 * Perfil "firebase-legacy" nunca se activa solo: para revivirlo hay que agregarlo a
 * SPRING_PROFILES_ACTIVE explicitamente y volver a poner "dev"/"prod" en CloudinaryFileStorageService
 * a un profile que no choque (dos @Service del mismo puerto activos a la vez rompen el arranque).
 */
@Configuration
@EnableConfigurationProperties(FirebaseSettings.class)
@Profile("firebase-legacy")
public class FirebaseAppConfig {

    private final FirebaseSettings settings;

    public FirebaseAppConfig(FirebaseSettings settings) { this.settings = settings; }

    @PostConstruct
    public void init() throws Exception {
        if (settings.credentialsBase64() == null || settings.credentialsBase64().isBlank()) return;
        if (!FirebaseApp.getApps().isEmpty()) return;
        byte[] json = Base64.getDecoder().decode(settings.credentialsBase64());
        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(GoogleCredentials.fromStream(new ByteArrayInputStream(json)))
                .setProjectId(settings.projectId())
                .setStorageBucket(settings.storageBucket())
                .build();
        FirebaseApp.initializeApp(options);
    }
}
