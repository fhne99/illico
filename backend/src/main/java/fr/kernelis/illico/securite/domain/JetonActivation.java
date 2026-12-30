package fr.kernelis.illico.securite.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * US-07 : un lien d'activation, à usage unique et limité dans le temps.
 * Le jeton lui-même n'est jamais conservé, seulement son empreinte : il n'existe que dans le mail envoyé.
 */
@Entity
@Table(name = "jeton_activation")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JetonActivation {

    /** Durée de validité d'un lien : une semaine laisse le temps d'une absence, sans laisser traîner le lien. */
    public static final Duration VALIDITE = Duration.ofDays(7);

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID utilisateurId;

    @Column(nullable = false, updatable = false, length = 64)
    private String empreinte;

    @Column(nullable = false, updatable = false, length = 64)
    private String secretTotpPropose;

    @Column(nullable = false, updatable = false)
    private Instant creeLe;

    @Column(nullable = false, updatable = false)
    private Instant expireLe;

    private Instant utiliseLe;

    private Instant annuleLe;

    private JetonActivation(UUID utilisateurId, String empreinte, String secretTotpPropose, Instant creeLe) {
        this.utilisateurId = utilisateurId;
        this.empreinte = empreinte;
        this.secretTotpPropose = secretTotpPropose;
        this.creeLe = creeLe;
        this.expireLe = creeLe.plus(VALIDITE);
    }

    public static JetonActivation emettre(UUID utilisateurId, String empreinte, String secretTotpPropose,
                                          Instant maintenant) {
        if (utilisateurId == null || empreinte == null || secretTotpPropose == null || maintenant == null) {
            throw new IllegalArgumentException("Le compte, l'empreinte et le secret sont obligatoires");
        }
        return new JetonActivation(utilisateurId, empreinte, secretTotpPropose, maintenant);
    }

    /** Ni utilisé, ni remplacé par un lien plus récent, ni expiré. */
    public boolean estUtilisable(Instant maintenant) {
        return utiliseLe == null && annuleLe == null && maintenant.isBefore(expireLe);
    }

    public void utiliser(Instant maintenant) {
        if (!estUtilisable(maintenant)) {
            throw new IllegalStateException("Ce lien d'activation n'est plus valable");
        }
        this.utiliseLe = maintenant;
    }

    /** Un nouveau lien remplace celui-ci, ou le compte est désactivé avant son activation. */
    public void annuler(Instant maintenant) {
        if (utiliseLe == null && annuleLe == null) {
            this.annuleLe = maintenant;
        }
    }
}
