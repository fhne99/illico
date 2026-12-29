package fr.kernelis.illico.patrimoine.domain;

import java.util.regex.Pattern;

/**
 * Code attribué par le logiciel de gestion locative à une résidence, un logement ou un locataire.
 * C'est la clé qui relie Illico à sa source : un import retrouve par ce code ce qu'il a déjà créé.
 */
public record CodeExterne(String valeur) {

    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9_-]{1,20}");

    public CodeExterne {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw new IllegalArgumentException(
                "Un code fait de 1 à 20 caractères : lettres, chiffres, tiret ou tiret bas");
        }
    }

    public static boolean estValide(String valeur) {
        return valeur != null && FORMAT.matcher(valeur).matches();
    }
}
