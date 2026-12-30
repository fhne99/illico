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

/**
 * Le titulaire du bail d'un logement. Un locataire parti n'est pas supprimé : ses anciennes demandes
 * restent rattachées à lui. Une fois parti, il peut obtenir l'effacement de ses données (US-05).
 */
@Entity
@Table(name = "locataire")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Locataire {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(length = 10)
    private String civilite;

    @Column(nullable = false, length = 80)
    private String nom;

    @Column(length = 80)
    private String prenom;

    @Column(length = 20)
    private String telephone;

    @Column(length = 254)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "logement_id")
    private Logement logement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatutLocataire statut;

    @Version
    private long version;

    private Locataire(CodeExterne code, Coordonnees coordonnees, Logement logement) {
        this.code = code.valeur();
        appliquer(coordonnees);
        this.logement = logement;
        this.statut = StatutLocataire.EN_PLACE;
    }

    /** Un nouveau locataire, titulaire du bail du logement. */
    public static Locataire titulaire(CodeExterne code, Coordonnees coordonnees, Logement logement) {
        Objects.requireNonNull(code, "Le code du locataire est obligatoire");
        Objects.requireNonNull(logement, "Un locataire en place occupe un logement");
        return new Locataire(code, Objects.requireNonNull(coordonnees), logement);
    }

    /** Reprend les coordonnées de la source ; indique si quelque chose a changé. */
    public boolean mettreAJour(Coordonnees coordonnees) {
        boolean change = !coordonnees().equals(coordonnees);
        appliquer(Objects.requireNonNull(coordonnees));
        return change;
    }

    /** Devient titulaire du bail de ce logement : un emménagement, ou un retour après un départ. */
    public boolean occuper(Logement logement) {
        Objects.requireNonNull(logement, "Un locataire en place occupe un logement");
        boolean change = statut != StatutLocataire.EN_PLACE || this.logement != logement;
        this.logement = logement;
        this.statut = StatutLocataire.EN_PLACE;
        return change;
    }

    /** Le bail a pris fin : le locataire garde le lien avec son dernier logement, pour l'historique. */
    public void partir() {
        this.statut = StatutLocataire.PARTI;
    }

    public boolean estEnPlace() {
        return statut == StatutLocataire.EN_PLACE;
    }

    /**
     * US-05 : tant que le bail court, ses coordonnées servent à l'exécuter (l'entretien du logement est
     * une obligation du bailleur) : le droit à l'effacement ne s'applique pas. Elles viennent d'ailleurs
     * du logiciel de gestion locative, et l'import de la nuit les reprendrait.
     */
    public void verifierQuIlPeutEtreEfface() {
        if (estEnPlace()) {
            throw new IllegalStateException("Ce locataire est toujours titulaire de son bail : ses coordonnées "
                + "servent à exécuter le bail et ne peuvent pas être effacées. Elles se corrigent dans le "
                + "logiciel de gestion locative.");
        }
    }

    public Coordonnees coordonnees() {
        return new Coordonnees(civilite, nom, prenom, telephone, email);
    }

    private void appliquer(Coordonnees coordonnees) {
        this.civilite = coordonnees.civilite();
        this.nom = coordonnees.nom();
        this.prenom = coordonnees.prenom();
        this.telephone = coordonnees.telephone();
        this.email = coordonnees.email();
    }
}
