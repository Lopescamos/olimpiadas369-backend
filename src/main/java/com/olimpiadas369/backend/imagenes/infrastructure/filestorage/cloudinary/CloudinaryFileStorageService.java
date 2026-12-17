package com.olimpiadas369.backend.imagenes.infrastructure.filestorage.cloudinary;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.olimpiadas369.backend.imagenes.application.internal.outboundservices.storage.FileStorageService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * Reemplaza a Firebase Storage como proveedor activo (ver state/estado-imagenes.md): Firebase
 * exige plan Blaze (tarjeta registrada) incluso dentro de su cuota gratuita, Cloudinary no.
 */
@Service
@EnableConfigurationProperties(CloudinarySettings.class)
@Profile({"dev", "prod"})
public class CloudinaryFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryFileStorageService.class);

    private final Cloudinary cloudinary;
    private final CloudinarySettings settings;

    public CloudinaryFileStorageService(CloudinarySettings settings) {
        this.settings = settings;
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", settings.cloudName(),
                "api_key", settings.apiKey(),
                "api_secret", settings.apiSecret(),
                "secure", true
        ));
    }

    @PostConstruct
    void avisarLimitacionPlanGratuito() {
        log.warn("CloudinaryFileStorageService: el plan gratuito de Cloudinary no soporta auth_token " +
                "con expiracion, asi que signedReadUrl() devuelve una URL firmada (tipo 'authenticated') " +
                "que NO expira sola - el parametro expirationSeconds se ignora. Ver state/estado-imagenes.md.");
    }

    @Override
    public String upload(String path, byte[] content, String contentType) {
        try {
            cloudinary.uploader().upload(content, ObjectUtils.asMap(
                    "public_id", publicId(path),
                    "resource_type", "image",
                    "type", "authenticated",
                    "overwrite", true
            ));
            return path;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public String signedReadUrl(String path, int expirationSeconds) {
        return cloudinary.url()
                .resourceType("image")
                .type("authenticated")
                .signed(true)
                .generate(publicId(path));
    }

    @Override
    public void delete(String path) {
        try {
            cloudinary.uploader().destroy(publicId(path), ObjectUtils.asMap(
                    "resource_type", "image",
                    "type", "authenticated"
            ));
        } catch (IOException ignored) { }
    }

    private String publicId(String path) {
        String folder = settings.folder();
        return (folder == null || folder.isBlank()) ? path : folder + "/" + path;
    }
}
