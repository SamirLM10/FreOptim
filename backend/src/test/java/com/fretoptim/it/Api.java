package com.fretoptim.it;

import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonStructure;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Petit client HTTP pour les tests d'intégration (application réellement déployée sur WildFly). */
final class Api {

    static final String BASE = System.getProperty("it.baseUrl", "http://localhost:8080/fretoptim") + "/api";
    static final String MDP_DEMO = "ENSIASD2026";
    static final String ADMIN = "ENSIASD@admin.com";
    static final String CHARGEUR = "ENSIASD@CHARGEUR.com";
    static final String TRANSPORTEUR = "ENSIASD@TRANSPORTEUR.com";

    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    record Reponse(int status, String corps) {
        JsonObject json() {
            try (JsonReader r = Json.createReader(new StringReader(corps))) {
                JsonStructure s = r.read();
                return s.asJsonObject();
            }
        }
    }

    private Api() {
    }

    static Reponse get(String chemin, String jeton) {
        return envoyer(HttpRequest.newBuilder(URI.create(BASE + chemin)).GET(), jeton);
    }

    static Reponse post(String chemin, String jeton, String json) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(BASE + chemin))
                .POST(json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
        if (json != null) {
            b.header("Content-Type", "application/json");
        }
        return envoyer(b, jeton);
    }

    private static Reponse envoyer(HttpRequest.Builder b, String jeton) {
        b.header("Accept", "application/json").timeout(Duration.ofSeconds(30));
        if (jeton != null) {
            b.header("Authorization", "Bearer " + jeton);
        }
        try {
            HttpResponse<String> r = CLIENT.send(b.build(), HttpResponse.BodyHandlers.ofString());
            return new Reponse(r.statusCode(), r.body());
        } catch (IOException e) {
            throw new IllegalStateException("Serveur injoignable sur " + BASE + " (WildFly démarré ?)", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    static Reponse connexion(String email, String motDePasse) {
        return post("/auth/login", null, Json.createObjectBuilder()
                .add("email", email).add("motDePasse", motDePasse).build().toString());
    }

    /** Jeton de connexion ; échoue si la connexion ne renvoie pas 200. */
    static String jeton(String email, String motDePasse) {
        Reponse r = connexion(email, motDePasse);
        if (r.status() != 200) {
            throw new AssertionError("Connexion de " + email + " : HTTP " + r.status() + " " + r.corps());
        }
        return r.json().getString("token");
    }

    /** Corps d'inscription avec des valeurs uniques (e-mail et RC). */
    static String inscription(String type, String suffixe, String motDePasse) {
        return Json.createObjectBuilder()
                .add("typeEntreprise", type)
                .add("raisonSociale", "IT " + type + " " + suffixe)
                .add("numeroRC", "IT-RC-" + suffixe)
                .add("telephone", "+212 600 000 000")
                .add("adresse", "1 rue des tests")
                .add("villeId", premiereVille())
                .add("nomComplet", "Testeur " + suffixe)
                .add("email", "it." + suffixe + "@test.fretoptim.local")
                .add("motDePasse", motDePasse)
                .build().toString();
    }

    static long premiereVille() {
        Reponse r = get("/cities", null);
        if (r.status() != 200) {
            throw new AssertionError("GET /cities : HTTP " + r.status());
        }
        try (JsonReader reader = Json.createReader(new StringReader(r.corps()))) {
            return reader.readArray().getJsonObject(0).getJsonNumber("id").longValue();
        }
    }

    static String suffixeUnique() {
        return Long.toString(System.nanoTime(), 36);
    }
}
