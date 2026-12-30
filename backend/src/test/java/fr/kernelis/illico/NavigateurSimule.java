package fr.kernelis.illico;

import fr.kernelis.illico.securite.domain.Base32;
import fr.kernelis.illico.securite.domain.Totp;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Imite le comportement d'un navigateur et de l'application Angular :
 * conserve les cookies d'une réponse à l'autre et renvoie le jeton CSRF dans l'en-tête attendu.
 * Les cookies sont gérés à la main, car le cookie de session est marqué « Secure »
 * et un client HTTP standard refuserait de le renvoyer sur http://localhost.
 * Partagé par les tests d'API de tous les modules.
 */
public class NavigateurSimule {

    private final HttpClient client = HttpClient.newHttpClient();
    private final Map<String, String> cookies = new LinkedHashMap<>();
    private final int port;
    private List<String> derniersCookiesRecus = List.of();

    public NavigateurSimule(int port) {
        this.port = port;
    }

    public HttpResponse<String> get(String chemin) throws Exception {
        return envoyer(requete(chemin).GET());
    }

    public HttpResponse<String> postJson(String chemin, String corpsJson) throws Exception {
        if (!cookies.containsKey("XSRF-TOKEN")) {
            get("/api/auth/csrf");
        }
        return envoyer(requete(chemin)
            .header("Content-Type", "application/json")
            .header("X-XSRF-TOKEN", cookies.get("XSRF-TOKEN"))
            .POST(HttpRequest.BodyPublishers.ofString(corpsJson)));
    }

    public HttpResponse<String> putJson(String chemin, String corpsJson) throws Exception {
        if (!cookies.containsKey("XSRF-TOKEN")) {
            get("/api/auth/csrf");
        }
        return envoyer(requete(chemin)
            .header("Content-Type", "application/json")
            .header("X-XSRF-TOKEN", cookies.get("XSRF-TOKEN"))
            .PUT(HttpRequest.BodyPublishers.ofString(corpsJson)));
    }

    public String cookie(String nom) {
        return cookies.get(nom);
    }

    /** En-têtes Set-Cookie bruts de la dernière réponse, pour vérifier les attributs de sécurité. */
    public List<String> derniersCookiesRecus() {
        return derniersCookiesRecus;
    }

    /**
     * Parcours complet de connexion en deux étapes, pour les tests qui ont besoin d'un utilisateur connecté.
     * Le code est celui qu'afficherait l'application d'authentification de l'utilisateur à cet instant.
     */
    public void seConnecter(String identifiant, String motDePasse, String secretTotp) throws Exception {
        HttpResponse<String> motDePasseVerifie = postJson("/api/auth/connexion",
            "{\"identifiant\":\"" + identifiant + "\",\"motDePasse\":\"" + motDePasse + "\"}");
        exigerSucces(motDePasseVerifie, "mot de passe");
        String code = Totp.code(Base32.decoder(secretTotp), Totp.pas(Instant.now()), 6);
        exigerSucces(postJson("/api/auth/second-facteur", "{\"code\":\"" + code + "\"}"), "second facteur");
    }

    private static void exigerSucces(HttpResponse<String> reponse, String etape) {
        if (reponse.statusCode() != 200) {
            throw new IllegalStateException("Connexion de test refusée à l'étape " + etape + " : " + reponse.statusCode());
        }
    }

    private HttpRequest.Builder requete(String chemin) {
        HttpRequest.Builder requete = HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin));
        if (!cookies.isEmpty()) {
            requete.header("Cookie", cookies.entrySet().stream()
                .map(cookie -> cookie.getKey() + "=" + cookie.getValue())
                .collect(Collectors.joining("; ")));
        }
        return requete;
    }

    private HttpResponse<String> envoyer(HttpRequest.Builder requete) throws Exception {
        HttpResponse<String> reponse = client.send(requete.build(), HttpResponse.BodyHandlers.ofString());
        derniersCookiesRecus = reponse.headers().allValues("Set-Cookie");
        for (String entete : derniersCookiesRecus) {
            String paire = entete.split(";", 2)[0];
            String nom = paire.substring(0, paire.indexOf('='));
            String valeur = paire.substring(paire.indexOf('=') + 1);
            boolean supprime = valeur.isEmpty() || entete.contains("Max-Age=0");
            if (supprime) {
                cookies.remove(nom);
            } else {
                cookies.put(nom, valeur);
            }
        }
        return reponse;
    }
}
