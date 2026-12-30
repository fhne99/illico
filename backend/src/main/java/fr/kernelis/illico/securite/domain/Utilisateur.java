package fr.kernelis.illico.securite.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Compte d'un utilisateur d'Illico.
 * Pas d'accesseurs en écriture : l'état du compte n'évolue que par des méthodes métier,
 * ajoutées au fil des tâches (activation, échecs de connexion, verrouillage).
 */
@Entity
@Table(name = "utilisateur")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // exigé par JPA, inaccessible au reste du code
public class Utilisateur {

    /** Nombre d'échecs consécutifs (mot de passe ou code) qui déclenche le verrouillage. */
    public static final int SEUIL_ECHECS = 5;
    /** Verrouillage temporaire plutôt que définitif : un attaquant ne peut pas bloquer un compte durablement. */
    public static final Duration DUREE_VERROUILLAGE = Duration.ofMinutes(15);
    /** US-07 : au-delà de 90 jours sans connexion, un compte actif est signalé à l'administrateur. */
    public static final int JOURS_AVANT_SIGNALEMENT = 90;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Convert(converter = IdentifiantNormaliseConverter.class)
    @Column(nullable = false, unique = true, length = 254)
    private IdentifiantNormalise identifiant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutCompte statut;

    private String motDePasseHache;

    private String secretTotp;

    private Long dernierPasTotp;

    @Column(nullable = false)
    private int echecsConsecutifs;

    private Instant verrouilleJusqua;

    private Instant derniereConnexion;

    /** US-07 : date d'activation, point de départ de l'inactivité d'un compte jamais utilisé. */
    private Instant activeLe;

    @Column(nullable = false, updatable = false)
    private Instant creeLe;

    @Column(nullable = false)
    private Instant modifieLe;

    /** US-03 : la résidence d'un responsable de résidence, par son code dans le logiciel de gestion locative. */
    @Column(name = "code_residence", length = 20)
    private String codeResidence;

    @Version
    private long version;

    private Utilisateur(String identifiant, Role role) {
        this.identifiant = new IdentifiantNormalise(identifiant);
        this.role = role;
        this.statut = StatutCompte.EN_ATTENTE_ACTIVATION;
    }

    /**
     * Crée un compte en attente d'activation : il ne permet aucune connexion tant qu'il n'est pas activé.
     * L'identifiant saisi est normalisé (voir {@link IdentifiantNormalise}).
     */
    public static Utilisateur creer(String identifiant, Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire");
        }
        return new Utilisateur(identifiant, role);
    }

    /**
     * Active le compte avec son mot de passe (déjà haché) et le secret de son second facteur,
     * à l'instant présent. Sert aux comptes de démonstration et aux tests.
     */
    public void activer(String motDePasseHache, String secretTotp) {
        activer(motDePasseHache, secretTotp, Instant.now());
    }

    /** US-07 : activation par le titulaire, depuis son lien d'activation. */
    public void activer(String motDePasseHache, String secretTotp, Instant maintenant) {
        if (statut != StatutCompte.EN_ATTENTE_ACTIVATION) {
            throw new IllegalStateException("Seul un compte en attente d'activation peut être activé");
        }
        if (motDePasseHache == null || motDePasseHache.isBlank() || secretTotp == null || secretTotp.isBlank()) {
            throw new IllegalArgumentException("Le mot de passe et le second facteur sont obligatoires");
        }
        this.motDePasseHache = motDePasseHache;
        this.secretTotp = secretTotp;
        this.statut = StatutCompte.ACTIF;
        this.activeLe = maintenant;
    }

    /**
     * Remplace le mot de passe d'un compte actif (empreinte déjà calculée).
     * Servira à la réinitialisation du mot de passe ; utilisé dès maintenant par le compte de démonstration.
     */
    public void remplacerMotDePasse(String nouveauMotDePasseHache) {
        if (statut != StatutCompte.ACTIF) {
            throw new IllegalStateException("Seul un compte actif peut changer de mot de passe");
        }
        if (nouveauMotDePasseHache == null || nouveauMotDePasseHache.isBlank()) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire");
        }
        this.motDePasseHache = nouveauMotDePasseHache;
    }

    /**
     * Ferme le compte : aucune connexion n'est plus possible, et les sessions ouvertes sont coupées
     * à la requête suivante. Par l'administrateur (US-07), ou à la fin du contrat de l'entreprise d'un technicien (US-08).
     */
    public void desactiver() {
        this.statut = StatutCompte.DESACTIVE;
    }

    /**
     * US-07 : l'administrateur change le rôle d'un compte. Un responsable de résidence doit être rattaché
     * à sa résidence ; un autre rôle perd ce rattachement. Un compte désactivé ne se modifie plus.
     */
    public void modifier(Role nouveauRole, String nouveauCodeResidence) {
        if (nouveauRole == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire");
        }
        if (statut == StatutCompte.DESACTIVE) {
            throw new IllegalStateException("Un compte désactivé ne peut plus être modifié");
        }
        this.role = nouveauRole;
        if (nouveauRole == Role.RESPONSABLE_RESIDENCE) {
            if (nouveauCodeResidence == null || nouveauCodeResidence.isBlank()) {
                throw new IllegalArgumentException("Un responsable de résidence doit être rattaché à sa résidence");
            }
            rattacherAResidence(nouveauCodeResidence.strip());
        } else {
            this.codeResidence = null;
        }
    }

    /**
     * US-07 : nombre de jours sans connexion d'un compte actif, depuis sa dernière connexion
     * ou, s'il ne s'est jamais connecté, depuis son activation. Vide pour un compte qui n'est pas actif.
     */
    public Optional<Long> joursSansConnexion(Instant maintenant) {
        if (statut != StatutCompte.ACTIF) {
            return Optional.empty();
        }
        Instant depuis = derniereConnexion != null ? derniereConnexion : activeLe != null ? activeLe : creeLe;
        return Optional.of(Duration.between(depuis, maintenant).toDays());
    }

    /** US-07 : actif, mais sans connexion depuis au moins 90 jours. */
    public boolean estASignaler(Instant maintenant) {
        return joursSansConnexion(maintenant).filter(jours -> jours >= JOURS_AVANT_SIGNALEMENT).isPresent();
    }

    /**
     * US-03 : rattache un responsable de résidence à sa résidence, désignée par son code. Le code reste valable
     * d'un import à l'autre : le compte peut être rattaché avant même le premier import du patrimoine.
     */
    public void rattacherAResidence(String code) {
        if (role != Role.RESPONSABLE_RESIDENCE) {
            throw new IllegalStateException("Seul un responsable de résidence est rattaché à une résidence");
        }
        if (code == null || !code.matches("[A-Za-z0-9_-]{1,20}")) {
            throw new IllegalArgumentException("Le code de la résidence est mal formé");
        }
        this.codeResidence = code;
    }

    public Optional<String> codeResidence() {
        return Optional.ofNullable(codeResidence);
    }

    /** Seul un compte actif, doté d'un mot de passe, peut tenter une connexion. */
    public boolean peutSeConnecter() {
        return statut == StatutCompte.ACTIF && motDePasseHache != null;
    }

    /** Le compte refuse toute tentative, même correcte, jusqu'à la fin du verrouillage. */
    public boolean estVerrouille(Instant maintenant) {
        return verrouilleJusqua != null && maintenant.isBefore(verrouilleJusqua);
    }

    /**
     * Enregistre un mot de passe ou un code faux. Au cinquième échec consécutif, le compte est verrouillé
     * pour 15 minutes et le compteur repart de zéro : après le verrouillage, cinq nouveaux essais sont permis.
     *
     * @return vrai si cet échec vient de verrouiller le compte
     */
    public boolean enregistrerEchec(Instant maintenant) {
        this.echecsConsecutifs++;
        if (echecsConsecutifs >= SEUIL_ECHECS) {
            this.verrouilleJusqua = maintenant.plus(DUREE_VERROUILLAGE);
            this.echecsConsecutifs = 0;
            return true;
        }
        return false;
    }

    /**
     * Enregistre une connexion réussie : le pas du code accepté est mémorisé pour empêcher sa réutilisation,
     * et le compteur d'échecs repart de zéro.
     */
    public void enregistrerConnexionReussie(long pasTotpAccepte, Instant instant) {
        this.dernierPasTotp = pasTotpAccepte;
        this.derniereConnexion = instant;
        this.echecsConsecutifs = 0;
        this.verrouilleJusqua = null;
    }

    @PrePersist
    void avantCreation() {
        Instant maintenant = Instant.now();
        this.creeLe = maintenant;
        this.modifieLe = maintenant;
    }

    @PreUpdate
    void avantModification() {
        this.modifieLe = Instant.now();
    }
}
