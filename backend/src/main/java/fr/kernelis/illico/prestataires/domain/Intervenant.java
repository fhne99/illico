package fr.kernelis.illico.prestataires.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Agrégat du contexte Prestataires : la régie ou une entreprise prestataire, ses corps de métier,
 * ses délais contractuels et ses techniciens. Les techniciens n'existent qu'au sein de leur intervenant :
 * on les ajoute par lui, et un technicien n'appartient qu'à un seul intervenant (US-08).
 */
@Entity
@Table(name = "intervenant")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Intervenant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12, updatable = false)
    private TypeIntervenant type;

    @Column(nullable = false)
    private boolean actif;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "intervenant_corps_de_metier", joinColumns = @JoinColumn(name = "intervenant_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "corps_de_metier", nullable = false, length = 20)
    private Set<CorpsDeMetier> corpsDeMetier = EnumSet.noneOf(CorpsDeMetier.class);

    /** Absents pour la régie, qui suit les délais du bailleur. */
    @Embedded
    private DelaisContractuels delais;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "intervenant_id", nullable = false)
    @OrderBy("nom, prenom")
    private List<Technicien> techniciens = new ArrayList<>();

    @Version
    private long version;

    @Transient
    private final List<IntervenantDesactive> evenements = new ArrayList<>();

    private Intervenant(String nom, TypeIntervenant type, Collection<CorpsDeMetier> corpsDeMetier,
                        DelaisContractuels delais) {
        this.type = type;
        this.actif = true;
        appliquer(nom, corpsDeMetier, delais);
    }

    /** Une entreprise prestataire, sous contrat : ses délais contractuels sont obligatoires. */
    public static Intervenant prestataire(String nom, Collection<CorpsDeMetier> corpsDeMetier,
                                          DelaisContractuels delais) {
        return new Intervenant(nom, TypeIntervenant.PRESTATAIRE, corpsDeMetier, delais);
    }

    /** La régie du bailleur. Elle est créée par la migration de la base ; cette fabrique sert aux tests. */
    public static Intervenant regie(String nom, Collection<CorpsDeMetier> corpsDeMetier) {
        return new Intervenant(nom, TypeIntervenant.REGIE, corpsDeMetier, null);
    }

    /** Modifie le nom, les corps de métier et, pour un prestataire, les délais du contrat. */
    public void modifier(String nom, Collection<CorpsDeMetier> corpsDeMetier, DelaisContractuels delais) {
        exigerActif();
        appliquer(nom, corpsDeMetier, delais);
    }

    /** Rattache un technicien à l'intervenant. Qu'il ne soit rattaché à aucun autre est vérifié par le service. */
    public Technicien ajouterTechnicien(String nom, String prenom, String identifiant) {
        exigerActif();
        Technicien technicien = new Technicien(nom, prenom, identifiant);
        if (techniciens.stream().anyMatch(t -> t.getIdentifiant().equals(technicien.getIdentifiant()))) {
            throw new ActionInterditeException("Ce technicien est déjà rattaché à cet intervenant");
        }
        techniciens.add(technicien);
        return technicien;
    }

    /**
     * Le contrat a pris fin : l'entreprise ne peut plus recevoir d'intervention, et les comptes de ses
     * techniciens sont désactivés par le contexte Identité et accès, qui écoute l'événement publié.
     */
    public void desactiver() {
        if (type == TypeIntervenant.REGIE) {
            throw new ActionInterditeException("La régie du bailleur ne peut pas être désactivée");
        }
        exigerActif();
        this.actif = false;
        evenements.add(new IntervenantDesactive(id,
            techniciens.stream().map(Technicien::getIdentifiant).toList()));
    }

    public boolean exerce(CorpsDeMetier metier) {
        return corpsDeMetier.contains(metier);
    }

    public List<IntervenantDesactive> retirerEvenements() {
        List<IntervenantDesactive> aPublier = List.copyOf(evenements);
        evenements.clear();
        return aPublier;
    }

    private void appliquer(String nom, Collection<CorpsDeMetier> corpsDeMetier, DelaisContractuels delais) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de l'intervenant est obligatoire");
        }
        if (corpsDeMetier == null || corpsDeMetier.isEmpty()) {
            throw new IllegalArgumentException("Un intervenant exerce au moins un corps de métier");
        }
        if (type == TypeIntervenant.PRESTATAIRE && delais == null) {
            throw new IllegalArgumentException("Un prestataire s'engage sur des délais contractuels");
        }
        this.nom = nom.strip();
        this.corpsDeMetier.clear();
        this.corpsDeMetier.addAll(corpsDeMetier);
        this.delais = type == TypeIntervenant.REGIE ? null : delais;
    }

    private void exigerActif() {
        if (!actif) {
            throw new ActionInterditeException("Le contrat de cet intervenant a pris fin : il est désactivé");
        }
    }
}
