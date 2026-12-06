package com.sante.config;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.io.InputStream;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import java.security.MessageDigest;

import java.util.Base64;
import java.util.Properties;

public final class AppConfig {

    private static final Properties CONFIG = loadConfiguration();

    private AppConfig() {
        // Classe utilitaire : aucune instance necessaire.
    }

    private static Properties loadConfiguration() {
        String configuredPath = System.getProperty("patient.config");

        if (configuredPath == null || configuredPath.isBlank()) {
            configuredPath = System.getenv("PATIENT_CONFIG");
        }

        Path configPath;

        if (configuredPath == null || configuredPath.isBlank()) {
            configPath = Path.of(
                    System.getProperty("user.home"),
                    "PatientConfig",
                    "patient.properties"
            );
        } else {
            configPath = Path.of(configuredPath.trim());
        }

        Properties properties = new Properties();

        try (InputStream input = Files.newInputStream(configPath)) {
            properties.load(input);
            return properties;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Impossible de lire la configuration : "
                            + configPath,
                    e
            );
        }
    }

    public static String get(String key) {
        String value = CONFIG.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Configuration manquante : " + key
            );
        }

        return value.trim();
    }

    private static void validatePatientId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Identifiant patient invalide."
            );
        }
    }

    // Emplacement de l'image QR dans le dossier externe.
    // Exemple : C:/PatientAssets/patient/57/qrcode/57-qrcode.jpg
    public static Path qrPath(int id) {
        validatePatientId(id);

        return Path.of(
                get("assets.directory"),
                "patient",
                Integer.toString(id),
                "qrcode",
                id + "-qrcode.jpg"
        );
    }

    // Jeton transmis dans le QR et verifie par l'API Java.
    public static String qrToken(int id) {
        validatePatientId(id);

        String secret = get("qr.secret");

        if (secret.length() < 32) {
            throw new IllegalStateException(
                    "qr.secret doit contenir au moins 32 caracteres."
            );
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec key = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(key);

            byte[] signature = mac.doFinal(
                    ("patient:" + id).getBytes(
                            StandardCharsets.UTF_8
                    )
            );

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(signature);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Impossible de generer le jeton du patient.",
                    e
            );
        }
    }

    // Utilise par RequestFilter avant de retourner les informations.
    public static boolean validQrToken(int id, String token) {
        if (id <= 0 || token == null || token.isBlank()) {
            return false;
        }

        byte[] expected = qrToken(id).getBytes(
                StandardCharsets.UTF_8
        );

        byte[] received = token.getBytes(
                StandardCharsets.UTF_8
        );

        return MessageDigest.isEqual(expected, received);
    }

    // Adresse PHP enregistree dans le QR.
    // Exemple : http://192.168.88.13:77/patient/57?token=...
    public static String patientUrl(int id) {
        validatePatientId(id);

        String base = get("patient.base.url");

        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }

        return base + "/" + id + "?token=" + qrToken(id);
    }
}