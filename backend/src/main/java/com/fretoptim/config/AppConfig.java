package com.fretoptim.config;

import jakarta.enterprise.context.ApplicationScoped;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Configuration lue dans les variables d'environnement (fichier .env chargé par scripts/start-wildfly.ps1).
 * Aucun secret n'est écrit dans le code ni dans le dépôt.
 */
@ApplicationScoped
public class AppConfig {

    /** Durée de validité d'un jeton de connexion (hypothèse H9 validée). */
    public static final Duration DUREE_JETON = Duration.ofHours(8);
    private static final int TAILLE_MIN_SECRET = 32;

    public byte[] jwtSecret() {
        String secret = System.getenv("FRETOPTIM_JWT_SECRET");
        if (secret == null || secret.length() < TAILLE_MIN_SECRET) {
            throw new IllegalStateException(
                    "FRETOPTIM_JWT_SECRET absent ou trop court (minimum " + TAILLE_MIN_SECRET + " caractères)");
        }
        return secret.getBytes(StandardCharsets.UTF_8);
    }

    /** true = comptes de démonstration ENSIASD actifs (jamais en déploiement réel). */
    public boolean demoAccounts() {
        return "true".equalsIgnoreCase(System.getenv("FRETOPTIM_DEMO_ACCOUNTS"));
    }
}
