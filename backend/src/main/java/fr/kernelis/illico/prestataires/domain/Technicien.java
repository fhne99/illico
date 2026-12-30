package fr.kernelis.illico.prestataires.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Personne de la régie ou d'un prestataire qui se rend sur place. Elle appartient à un seul intervenant
 * (US-08). Son adresse professionnelle est l'identifiant de son compte de connexion, créé par l'administrateur
 * (US-07) : c'est par elle que la désactivation de l'entreprise atteint le compte.
 */
@Entity
@Table(name = "technicien")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Technicien {

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 80)
    private String nom;

    @Column(length = 80)
    private String prenom;

    @Column(nullable = false, unique = true, length = 254)
    private String identifiant;

    Technicien(String nom, String prenom, String identifiant) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du technicien est obligatoire");
        }
        this.nom = nom.strip();
        this.prenom = prenom == null || prenom.isBlank() ? null : prenom.strip();
        this.identifiant = identifiantNormalise(identifiant);
    }

    /** Même normalisation que les identifiants de connexion : sans espaces, en minuscules. */
    public static String identifiantNormalise(String identifiant) {
        String valeur = identifiant == null ? "" : identifiant.strip().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(valeur).matches()) {
            throw new IllegalArgumentException("L'adresse électronique professionnelle du technicien est mal formée");
        }
        return valeur;
    }
}
