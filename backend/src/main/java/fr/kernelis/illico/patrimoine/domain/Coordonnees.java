package fr.kernelis.illico.patrimoine.domain;

import java.util.regex.Pattern;

/**
 * Ce qu'Illico garde d'un locataire pour le joindre, et rien de plus (minimisation, RGPD) :
 * civilité, nom, prénom, téléphone, adresse électronique.
 */
public record Coordonnees(String civilite, String nom, String prenom, String telephone, String email) {

    private static final Pattern TELEPHONE = Pattern.compile("0[1-9]\\d{8}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    public Coordonnees {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du locataire est obligatoire");
        }
        nom = nom.strip();
        civilite = videEnNull(civilite);
        prenom = videEnNull(prenom);
        telephone = telephoneNormalise(telephone);
        email = videEnNull(email);
        if (telephone != null && !TELEPHONE.matcher(telephone).matches()) {
            throw new IllegalArgumentException("Le téléphone est un numéro français à dix chiffres");
        }
        if (email != null && !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("L'adresse électronique est mal formée");
        }
    }

    /** « 06 39 98 00 01 » et « 06.39.98.00.01 » sont le même numéro. */
    private static String telephoneNormalise(String telephone) {
        String valeur = videEnNull(telephone);
        return valeur == null ? null : valeur.replaceAll("[\\s.]", "");
    }

    private static String videEnNull(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.strip();
    }
}
