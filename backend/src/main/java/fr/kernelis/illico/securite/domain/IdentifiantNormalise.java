package fr.kernelis.illico.securite.domain;

import java.util.Locale;

/**
 * Identifiant de connexion, comparé sans tenir compte des espaces ni des majuscules :
 * « Sophie.Martin@exemple.fr » et « sophie.martin@exemple.fr » désignent le même compte.
 * Value object : immuable, et égal à tout autre identifiant de même valeur.
 */
public record IdentifiantNormalise(String valeur) {

    public IdentifiantNormalise {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("L'identifiant est obligatoire");
        }
        // Locale.ROOT : le résultat ne dépend pas de la langue du serveur (le « I » turc, par exemple)
        valeur = valeur.strip().toLowerCase(Locale.ROOT);
    }
}
