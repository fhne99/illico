package fr.kernelis.illico.securite.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * US-04 : une entrée du journal d'audit. Qui, quand, quoi, sur quel objet.
 * Immuable : aucune méthode ne la modifie, aucune colonne n'est modifiable, et la base refuse
 * toute modification (migration V8). L'identifiant de l'auteur est recopié, pour que la trace
 * reste lisible après la suppression de son compte.
 */
@Entity
@Table(name = "entree_audit")
@Getter
@ToString
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EntreeAudit {

    /** Auteur des actions lancées sans utilisateur connecté (tâches planifiées). */
    public static final String SYSTEME = "système";

    /** Type d'objet des demandes d'intervention. */
    public static final String DEMANDE = "DEMANDE";

    /** Type d'objet des comptes utilisateurs (US-07). */
    public static final String COMPTE = "COMPTE";

    /** Type d'objet des locataires, désignés par leur code dans le logiciel de gestion locative (US-05). */
    public static final String LOCATAIRE = "LOCATAIRE";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private Instant survenueLe;

    @Column(updatable = false)
    private UUID auteurId;

    @Column(nullable = false, updatable = false, length = 254)
    private String auteurIdentifiant;

    @Enumerated(EnumType.STRING)
    @Column(updatable = false, length = 30)
    private Role auteurRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 40)
    private ActionAuditee action;

    @Column(nullable = false, updatable = false, length = 30)
    private String objetType;

    @Column(nullable = false, updatable = false, length = 60)
    private String objetReference;

    private EntreeAudit(Instant survenueLe, UUID auteurId, String auteurIdentifiant, Role auteurRole,
                        ActionAuditee action, String objetType, String objetReference) {
        this.survenueLe = survenueLe;
        this.auteurId = auteurId;
        this.auteurIdentifiant = auteurIdentifiant;
        this.auteurRole = auteurRole;
        this.action = action;
        this.objetType = objetType;
        this.objetReference = objetReference;
    }

    /** Une action d'un utilisateur connecté. */
    public static EntreeAudit par(UUID auteurId, String auteurIdentifiant, Role auteurRole, ActionAuditee action,
                                  String objetType, String objetReference, Instant survenueLe) {
        Objects.requireNonNull(auteurIdentifiant, "L'auteur est obligatoire");
        return creer(survenueLe, auteurId, auteurIdentifiant, auteurRole, action, objetType, objetReference);
    }

    /** Une action lancée sans utilisateur connecté, par une tâche planifiée. */
    public static EntreeAudit parLeSysteme(ActionAuditee action, String objetType, String objetReference,
                                           Instant survenueLe) {
        return creer(survenueLe, null, SYSTEME, null, action, objetType, objetReference);
    }

    private static EntreeAudit creer(Instant survenueLe, UUID auteurId, String auteurIdentifiant, Role auteurRole,
                                     ActionAuditee action, String objetType, String objetReference) {
        Objects.requireNonNull(survenueLe, "La date est obligatoire");
        Objects.requireNonNull(action, "L'action est obligatoire");
        if (objetType == null || objetType.isBlank() || objetReference == null || objetReference.isBlank()) {
            throw new IllegalArgumentException("L'objet concerné est obligatoire");
        }
        return new EntreeAudit(survenueLe, auteurId, auteurIdentifiant, auteurRole, action, objetType,
            objetReference);
    }
}
