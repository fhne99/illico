package fr.kernelis.illico.patrimoine.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Une résidence du bailleur, telle que la décrit le logiciel de gestion locative.
 * Illico ne la modifie jamais de lui-même : seul l'import met à jour ses informations.
 */
@Entity
@Table(name = "residence")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Residence {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 120)
    private String nom;

    @Embedded
    private Adresse adresse;

    @Version
    private long version;

    private Residence(CodeExterne code, String nom, Adresse adresse) {
        this.code = code.valeur();
        this.nom = nom;
        this.adresse = adresse;
    }

    public static Residence creer(CodeExterne code, String nom, Adresse adresse) {
        Objects.requireNonNull(code, "Le code de la résidence est obligatoire");
        return new Residence(code, obligatoire(nom), Objects.requireNonNull(adresse));
    }

    /** Reprend les informations de la source ; indique si quelque chose a changé. */
    public boolean mettreAJour(String nom, Adresse adresse) {
        boolean change = !this.nom.equals(nom) || !this.adresse.equals(adresse);
        this.nom = obligatoire(nom);
        this.adresse = Objects.requireNonNull(adresse);
        return change;
    }

    private static String obligatoire(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de la résidence est obligatoire");
        }
        return nom.strip();
    }
}
