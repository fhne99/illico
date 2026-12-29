package fr.kernelis.illico.patrimoine.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Un logement d'une résidence. Son identifiant est celui que les demandes référencent (LogementId). */
@Entity
@Table(name = "logement")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Logement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "residence_id", nullable = false)
    private Residence residence;

    @Column(length = 20)
    private String batiment;

    @Column(length = 10)
    private String etage;

    @Column(length = 20)
    private String porte;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 2)
    private TypeLogement type;

    @Version
    private long version;

    private Logement(CodeExterne code, Residence residence, Emplacement emplacement, TypeLogement type) {
        this.code = code.valeur();
        this.residence = residence;
        appliquer(emplacement);
        this.type = type;
    }

    public static Logement creer(CodeExterne code, Residence residence, Emplacement emplacement, TypeLogement type) {
        Objects.requireNonNull(code, "Le code du logement est obligatoire");
        Objects.requireNonNull(residence, "Un logement appartient à une résidence");
        Objects.requireNonNull(type, "Le type de logement est obligatoire");
        return new Logement(code, residence, Objects.requireNonNull(emplacement), type);
    }

    /** Reprend les informations de la source, y compris un changement de résidence ; indique si quelque chose a changé. */
    public boolean mettreAJour(Residence residence, Emplacement emplacement, TypeLogement type) {
        boolean change = this.residence != residence || !emplacement().equals(emplacement) || this.type != type;
        this.residence = Objects.requireNonNull(residence);
        appliquer(Objects.requireNonNull(emplacement));
        this.type = Objects.requireNonNull(type);
        return change;
    }

    public Emplacement emplacement() {
        return new Emplacement(batiment, etage, porte);
    }

    private void appliquer(Emplacement emplacement) {
        this.batiment = emplacement.batiment();
        this.etage = emplacement.etage();
        this.porte = emplacement.porte();
    }
}
