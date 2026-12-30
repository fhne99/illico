package fr.kernelis.illico.demandes.domain;

import fr.kernelis.illico.demandes.domain.echeance.CalculEcheance;
import fr.kernelis.illico.demandes.domain.echeance.Echeance;
import fr.kernelis.illico.demandes.domain.echeance.Urgence;
import fr.kernelis.illico.demandes.domain.statut.ActionDemande;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import fr.kernelis.illico.demandes.domain.statut.StatutDemandeConverter;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Racine de l'agrégat Demande : toute modification d'une demande ou de ses interventions passe par elle.
 * Elle garantit les règles métier :
 * <ul>
 *   <li>une intervention n'est planifiée qu'après la fin de la précédente ;</li>
 *   <li>la demande n'est close que lorsque toutes ses interventions sont terminées ;</li>
 *   <li>seules les transitions de statut autorisées sont possibles (pattern State) ;</li>
 *   <li>l'échéance est calculée à la saisie, puis recalculée à la qualification si l'urgence change.</li>
 * </ul>
 * Chaque changement de statut est enregistré comme événement du domaine, à publier après l'enregistrement.
 * Les instants sont fournis par l'appelant : le domaine ne lit jamais l'horloge lui-même.
 * <p>
 * Les annotations JPA sont un compromis assumé (ADR-0001) ; les value objects sans convertisseur
 * (localisation, échéance) sont rangés dans des colonnes simples et reconstruits par les accesseurs.
 */
@Entity
@Table(name = "demande")
public class Demande {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Verrou optimiste : deux gestionnaires qui modifient la même demande en même temps ne s'écrasent pas. */
    @Version
    private long version;

    @Convert(converter = NumeroDemandeConverter.class)
    @Column(nullable = false, unique = true, length = 11)
    private NumeroDemande numero;

    private UUID logementId;
    private UUID residenceId;
    @Column(length = 120)
    private String partieCommune;

    @Column(nullable = false, length = Signalement.LONGUEUR_MAX_DESCRIPTION)
    private String description;

    /** US-05 : le locataire en place lors de la saisie ; vide pour les parties communes, ou une fois effacé. */
    private UUID locataireId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Canal canal;

    @Column(nullable = false)
    private Instant saisieLe;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Categorie categorie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Urgence urgence;

    @Column(name = "echeance", nullable = false)
    private Instant dateEcheance;

    @Convert(converter = StatutDemandeConverter.class)
    @Column(nullable = false, length = 20)
    private StatutDemande statut = StatutDemande.NOUVELLE;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "demande_id", nullable = false)
    @OrderBy("ordre")
    private List<Intervention> interventions = new ArrayList<>();

    /** Événements en attente de publication : jamais enregistrés en base. */
    @Transient
    private List<StatutDemandeChange> evenements = new ArrayList<>();

    /** Exigé par JPA, inaccessible au reste du code. */
    protected Demande() {
    }

    private Demande(NumeroDemande numero, Signalement signalement, Canal canal, CalculEcheance calcul,
                    Instant maintenant) {
        this.numero = Objects.requireNonNull(numero, "Le numéro est obligatoire");
        Objects.requireNonNull(signalement, "Le signalement est obligatoire");
        Localisation lieu = signalement.localisation();
        this.logementId = lieu.logement() == null ? null : lieu.logement().valeur();
        this.residenceId = lieu.residence() == null ? null : lieu.residence().valeur();
        this.partieCommune = lieu.partieCommune();
        this.description = signalement.description();
        this.categorie = signalement.categorie();
        this.urgence = signalement.urgence();
        this.canal = canal;
        this.saisieLe = Objects.requireNonNull(maintenant, "L'instant de saisie est obligatoire");
        this.dateEcheance = calcul.calculer(urgence, maintenant).date();
    }

    /** Pattern Factory : demande saisie par le locataire lui-même, dans l'application. */
    public static Demande saisirEnLigne(NumeroDemande numero, Signalement signalement, CalculEcheance calcul,
                                        Instant maintenant) {
        return new Demande(numero, signalement, Canal.APPLICATION, calcul, maintenant);
    }

    /**
     * Pattern Factory : demande saisie par un gestionnaire pour le compte d'un locataire
     * qui a appelé, s'est présenté à l'agence ou a prévenu son responsable de résidence.
     */
    public static Demande saisirPourLeCompte(NumeroDemande numero, Signalement signalement, Canal canal,
                                             CalculEcheance calcul, Instant maintenant) {
        if (canal == null || canal == Canal.APPLICATION) {
            throw new IllegalArgumentException("Une saisie pour le compte d'un locataire précise par où il a prévenu");
        }
        return new Demande(numero, signalement, canal, calcul, maintenant);
    }

    /**
     * Le gestionnaire vérifie la demande, corrige si besoin sa catégorie et son urgence.
     * Le délai court à partir de la première qualification ; une requalification ne le recalcule
     * que si l'urgence change.
     */
    public void qualifier(Categorie categorie, Urgence urgence, CalculEcheance calcul, Instant maintenant) {
        Objects.requireNonNull(categorie, "La catégorie est obligatoire");
        Objects.requireNonNull(urgence, "L'urgence est obligatoire");
        boolean premiereQualification = statut == StatutDemande.NOUVELLE;
        StatutDemande suivant = statut.qualifier();
        if (premiereQualification || urgence != this.urgence) {
            this.dateEcheance = calcul.calculer(urgence, maintenant).date();
        }
        this.categorie = categorie;
        this.urgence = urgence;
        changerStatut(suivant, maintenant);
    }

    /** Ajoute une intervention à la fin de la chaîne : plombier, puis plaquiste, puis peintre… */
    public void ajouterIntervention(CorpsDeMetier corpsDeMetier, Instant maintenant) {
        StatutDemande suivant = statut.ajouterIntervention();
        interventions.add(new Intervention(interventions.size() + 1, corpsDeMetier));
        changerStatut(suivant, maintenant);
    }

    /**
     * Fixe ou reprogramme le rendez-vous de l'intervention courante, c'est-à-dire la première non terminée :
     * il est donc impossible de planifier une intervention avant la fin de la précédente.
     */
    public void planifier(Creneau creneau, IntervenantId intervenant, Instant maintenant) {
        StatutDemande suivant = statut.planifier();
        interventionCourante().planifier(creneau, intervenant);
        changerStatut(suivant, maintenant);
    }

    public void demarrerIntervention(Instant maintenant) {
        StatutDemande suivant = statut.demarrer();
        interventionCourante().demarrer();
        changerStatut(suivant, maintenant);
    }

    public void terminerIntervention(Instant maintenant) {
        Intervention courante = interventionCourante();
        boolean derniere = interventions.stream().filter(i -> i != courante).allMatch(Intervention::estTerminee);
        StatutDemande suivant = statut.terminerIntervention(derniere);
        courante.terminer();
        changerStatut(suivant, maintenant);
    }

    public void signalerAbsence(Instant maintenant) {
        StatutDemande suivant = statut.signalerAbsence();
        interventionCourante().signalerAbsence();
        changerStatut(suivant, maintenant);
    }

    /** Possible seulement au statut Terminée, donc quand toutes les interventions sont terminées. */
    public void cloturer(Instant maintenant) {
        changerStatut(statut.cloturer(), maintenant);
    }

    /**
     * Les actions possibles maintenant : celles que le statut autorise, et qui ont une intervention
     * sur laquelle porter. Sert à n'afficher que les boutons utilisables.
     */
    public Set<ActionDemande> actionsPossibles() {
        boolean uneInterventionATraiter = interventions.stream().anyMatch(i -> !i.estTerminee());
        Set<ActionDemande> possibles = EnumSet.noneOf(ActionDemande.class);
        for (ActionDemande action : ActionDemande.values()) {
            boolean viseUneIntervention = action == ActionDemande.PLANIFIER || action == ActionDemande.DEMARRER
                || action == ActionDemande.TERMINER || action == ActionDemande.SIGNALER_ABSENCE;
            if (action.estPermisePar(statut) && (!viseUneIntervention || uneInterventionATraiter)) {
                possibles.add(action);
            }
        }
        return possibles;
    }

    /** Rend les événements enregistrés depuis le dernier appel, pour les publier après l'enregistrement. */
    public List<StatutDemandeChange> retirerEvenements() {
        List<StatutDemandeChange> aPublier = List.copyOf(evenements);
        evenements.clear();
        return aPublier;
    }

    public NumeroDemande numero() {
        return numero;
    }

    public Localisation localisation() {
        return logementId != null
            ? Localisation.logement(new LogementId(logementId))
            : Localisation.partieCommune(new ResidenceId(residenceId), partieCommune);
    }

    public String description() {
        return description;
    }

    /** Remplace la description d'une demande dont le locataire a obtenu l'effacement de ses données (US-05). */
    public static final String DESCRIPTION_EFFACEE = "Description effacée à la demande du locataire.";

    /**
     * US-05 : rattache la demande au titulaire du bail en place lors de la saisie.
     * Seulement pour une demande dans un logement, et une seule fois.
     */
    public void rattacherAuLocataire(UUID locataire) {
        if (logementId == null) {
            throw new IllegalStateException("Une demande dans les parties communes ne concerne pas un locataire");
        }
        if (this.locataireId != null) {
            throw new IllegalStateException("La demande est déjà rattachée à un locataire");
        }
        this.locataireId = Objects.requireNonNull(locataire);
    }

    public Optional<UUID> locataire() {
        return Optional.ofNullable(locataireId);
    }

    /**
     * US-05 : le locataire a obtenu l'effacement de ses données. La demande reste, pour l'historique technique
     * du logement (lieu, catégorie, urgence, dates, statuts, interventions) ; le lien vers lui disparaît,
     * et la description, texte libre qui peut contenir un nom ou un numéro, est remplacée.
     */
    public void anonymiser() {
        this.locataireId = null;
        this.description = DESCRIPTION_EFFACEE;
    }

    public Canal canal() {
        return canal;
    }

    public Instant saisieLe() {
        return saisieLe;
    }

    public Categorie categorie() {
        return categorie;
    }

    public Urgence urgence() {
        return urgence;
    }

    public Echeance echeance() {
        return new Echeance(dateEcheance);
    }

    public StatutDemande statut() {
        return statut;
    }

    /** Les interventions dans l'ordre de la chaîne, en lecture seule. */
    public List<Intervention> interventions() {
        return Collections.unmodifiableList(interventions);
    }

    private Intervention interventionCourante() {
        Optional<Intervention> courante = interventions.stream().filter(i -> !i.estTerminee()).findFirst();
        return courante.orElseThrow(() -> new AucuneInterventionATraiterException(numero));
    }

    private void changerStatut(StatutDemande suivant, Instant maintenant) {
        if (!suivant.equals(statut)) {
            evenements.add(new StatutDemandeChange(numero, statut, suivant, maintenant));
            this.statut = suivant;
        }
    }
}
