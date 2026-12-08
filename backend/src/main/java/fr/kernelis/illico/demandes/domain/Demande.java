package fr.kernelis.illico.demandes.domain;

import fr.kernelis.illico.demandes.domain.echeance.CalculEcheance;
import fr.kernelis.illico.demandes.domain.echeance.Echeance;
import fr.kernelis.illico.demandes.domain.echeance.Urgence;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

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
 */
public final class Demande {

    private final NumeroDemande numero;
    private final Localisation localisation;
    private final String description;
    private final Canal canal;
    private final Instant saisieLe;
    private Categorie categorie;
    private Urgence urgence;
    private Echeance echeance;
    private StatutDemande statut = StatutDemande.NOUVELLE;
    private final List<Intervention> interventions = new ArrayList<>();
    private final List<StatutDemandeChange> evenements = new ArrayList<>();

    private Demande(NumeroDemande numero, Signalement signalement, Canal canal, CalculEcheance calcul,
                    Instant maintenant) {
        this.numero = Objects.requireNonNull(numero, "Le numéro est obligatoire");
        Objects.requireNonNull(signalement, "Le signalement est obligatoire");
        this.localisation = signalement.localisation();
        this.description = signalement.description();
        this.categorie = signalement.categorie();
        this.urgence = signalement.urgence();
        this.canal = canal;
        this.saisieLe = Objects.requireNonNull(maintenant, "L'instant de saisie est obligatoire");
        this.echeance = calcul.calculer(urgence, maintenant);
    }

    /** Pattern Factory : demande saisie par le locataire lui-même, dans l'application. */
    public static Demande saisirEnLigne(NumeroDemande numero, Signalement signalement, CalculEcheance calcul,
                                        Instant maintenant) {
        return new Demande(numero, signalement, Canal.APPLICATION, calcul, maintenant);
    }

    /**
     * Pattern Factory : demande saisie par un agent pour le compte d'un locataire
     * qui a appelé, s'est présenté à l'accueil ou a prévenu son responsable de résidence.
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
            this.echeance = calcul.calculer(urgence, maintenant);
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
        return localisation;
    }

    public String description() {
        return description;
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
        return echeance;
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
        return courante.orElseThrow(() -> new IllegalStateException(
            "La demande " + numero.libelle() + " n'a aucune intervention à traiter"));
    }

    private void changerStatut(StatutDemande suivant, Instant maintenant) {
        if (!suivant.equals(statut)) {
            evenements.add(new StatutDemandeChange(numero, statut, suivant, maintenant));
            this.statut = suivant;
        }
    }
}
