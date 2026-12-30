package fr.kernelis.illico.securite.domain;

import java.util.Locale;

/**
 * US-07 : règles d'un mot de passe choisi à l'activation. La longueur compte plus que la complexité :
 * douze caractères au moins, sans obligation de mélanger les types, mais pas l'identifiant lui-même.
 * Le second facteur et le verrouillage après cinq échecs (US-01) complètent la protection.
 */
public final class PolitiqueMotDePasse {

    public static final int LONGUEUR_MINIMALE = 12;
    /** Borne haute : Argon2 est volontairement coûteux, un mot de passe démesuré saturerait le serveur. */
    public static final int LONGUEUR_MAXIMALE = 128;

    private PolitiqueMotDePasse() {
    }

    /** @throws IllegalArgumentException avec un message destiné au titulaire du compte */
    public static void verifier(String motDePasse, IdentifiantNormalise identifiant) {
        if (motDePasse == null || motDePasse.codePointCount(0, motDePasse.length()) < LONGUEUR_MINIMALE) {
            throw new IllegalArgumentException(
                "Le mot de passe doit contenir au moins " + LONGUEUR_MINIMALE + " caractères");
        }
        if (motDePasse.length() > LONGUEUR_MAXIMALE) {
            throw new IllegalArgumentException(
                "Le mot de passe ne doit pas dépasser " + LONGUEUR_MAXIMALE + " caractères");
        }
        String saisi = motDePasse.strip().toLowerCase(Locale.ROOT);
        String adresse = identifiant.valeur();
        String nom = adresse.contains("@") ? adresse.substring(0, adresse.indexOf('@')) : adresse;
        if (saisi.equals(adresse) || saisi.equals(nom)) {
            throw new IllegalArgumentException("Le mot de passe ne doit pas être votre identifiant");
        }
    }
}
