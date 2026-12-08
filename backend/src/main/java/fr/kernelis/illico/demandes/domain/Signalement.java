package fr.kernelis.illico.demandes.domain;

import fr.kernelis.illico.demandes.domain.echeance.Urgence;
import java.util.Objects;

/**
 * Ce que signale la personne qui fait la demande : où, quoi, et la gravité qu'elle estime.
 * La catégorie et l'urgence sont vérifiées, et corrigées si besoin, à la qualification.
 */
public record Signalement(Localisation localisation, String description, Categorie categorie, Urgence urgence) {

    static final int LONGUEUR_MAX_DESCRIPTION = 2000;

    public Signalement {
        Objects.requireNonNull(localisation, "La localisation est obligatoire");
        Objects.requireNonNull(categorie, "La catégorie est obligatoire");
        Objects.requireNonNull(urgence, "L'urgence est obligatoire");
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("La description du problème est obligatoire");
        }
        description = description.strip();
        if (description.length() > LONGUEUR_MAX_DESCRIPTION) {
            throw new IllegalArgumentException(
                "La description ne doit pas dépasser " + LONGUEUR_MAX_DESCRIPTION + " caractères");
        }
    }
}
