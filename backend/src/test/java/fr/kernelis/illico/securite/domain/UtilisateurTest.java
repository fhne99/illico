package fr.kernelis.illico.securite.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class UtilisateurTest {

    private static final String IDENTIFIANT = "sophie.martin@logis-estuaire.fr";

    /** Les règles de normalisation sont testées dans IdentifiantNormaliseTest ; ici, seulement leur application. */
    @Test
    void le_compte_conserve_l_identifiant_normalise() {
        Utilisateur utilisateur = Utilisateur.creer("  Sophie.Martin@Logis-Estuaire.fr ", Role.GESTIONNAIRE);

        assertThat(utilisateur.getIdentifiant()).isEqualTo(new IdentifiantNormalise(IDENTIFIANT));
    }

    @Test
    void un_compte_sans_role_est_refuse() {
        assertThatThrownBy(() -> Utilisateur.creer(IDENTIFIANT, null))
            .isInstanceOf(IllegalArgumentException.class);
    }

    /** Sécurité : un compte qui vient d'être créé ne doit permettre aucune connexion avant son activation. */
    @Test
    void un_nouveau_compte_ne_peut_pas_se_connecter_avant_son_activation() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);

        assertThat(utilisateur.getStatut()).isEqualTo(StatutCompte.EN_ATTENTE_ACTIVATION);
        assertThat(utilisateur.peutSeConnecter()).isFalse();
        assertThat(utilisateur.getEchecsConsecutifs()).isZero();
    }

    @Test
    void un_compte_active_peut_se_connecter() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);

        utilisateur.activer("{argon2}empreinte", "JBSWY3DPEHPK3PXP");

        assertThat(utilisateur.getStatut()).isEqualTo(StatutCompte.ACTIF);
        assertThat(utilisateur.peutSeConnecter()).isTrue();
    }

    /** L'activation fixe le mot de passe et le second facteur : la rejouer permettrait de les remplacer. */
    @Test
    void un_compte_deja_actif_ne_peut_pas_etre_reactive() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);
        utilisateur.activer("{argon2}empreinte", "JBSWY3DPEHPK3PXP");

        assertThatThrownBy(() -> utilisateur.activer("{argon2}autre", "KRSXG5CTMVRXEZLU"))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void l_activation_exige_un_mot_de_passe_et_un_second_facteur() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);

        assertThatThrownBy(() -> utilisateur.activer("{argon2}empreinte", null))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(utilisateur.peutSeConnecter()).isFalse();
    }
    /** Le pas mémorisé est ce qui empêche un code déjà utilisé de resservir. */
    @Test
    void une_connexion_reussie_memorise_le_code_utilise_et_l_heure_de_connexion() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);
        utilisateur.activer("{argon2}empreinte", "JBSWY3DPEHPK3PXP");
        Instant instant = Instant.parse("2027-02-01T09:00:00Z");

        utilisateur.enregistrerConnexionReussie(56_560_000L, instant);

        assertThat(utilisateur.getDernierPasTotp()).isEqualTo(56_560_000L);
        assertThat(utilisateur.getDerniereConnexion()).isEqualTo(instant);
        assertThat(utilisateur.getEchecsConsecutifs()).isZero();
    }
    private static final Instant T0 = Instant.parse("2027-02-01T09:00:00Z");

    private static Utilisateur compteActifPourTest() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);
        utilisateur.activer("{argon2}empreinte", "JBSWY3DPEHPK3PXP");
        return utilisateur;
    }

    private static void echouer(Utilisateur utilisateur, int fois) {
        for (int i = 0; i < fois; i++) {
            utilisateur.enregistrerEchec(T0);
        }
    }

    @Test
    void quatre_echecs_consecutifs_ne_verrouillent_pas_le_compte() {
        Utilisateur utilisateur = compteActifPourTest();

        echouer(utilisateur, 4);

        assertThat(utilisateur.estVerrouille(T0)).isFalse();
    }

    @Test
    void le_cinquieme_echec_verrouille_le_compte_pendant_quinze_minutes() {
        Utilisateur utilisateur = compteActifPourTest();

        echouer(utilisateur, 5);

        assertThat(utilisateur.estVerrouille(T0.plusSeconds(15 * 60 - 1))).isTrue();
        assertThat(utilisateur.estVerrouille(T0.plusSeconds(15 * 60))).isFalse();
    }

    /** Le seuil porte sur des échecs consécutifs : une connexion réussie efface les précédents. */
    @Test
    void une_connexion_reussie_remet_le_compteur_d_echecs_a_zero() {
        Utilisateur utilisateur = compteActifPourTest();
        echouer(utilisateur, 4);

        utilisateur.enregistrerConnexionReussie(1L, T0);
        echouer(utilisateur, 4);

        assertThat(utilisateur.estVerrouille(T0)).isFalse();
    }

    /** Après un verrouillage, l'utilisateur retrouve cinq essais, pas un seul. */
    @Test
    void apres_la_fin_du_verrouillage_un_nouvel_echec_ne_reverrouille_pas_aussitot() {
        Utilisateur utilisateur = compteActifPourTest();
        echouer(utilisateur, 5);
        Instant apresVerrouillage = T0.plus(Utilisateur.DUREE_VERROUILLAGE).plusSeconds(1);

        utilisateur.enregistrerEchec(apresVerrouillage);

        assertThat(utilisateur.estVerrouille(apresVerrouillage)).isFalse();
    }
    /** Le verrouillage doit être signalé une fois, au moment précis où il se produit, pour être journalisé. */
    @Test
    void seul_l_echec_qui_declenche_le_verrouillage_le_signale() {
        Utilisateur utilisateur = compteActifPourTest();
        echouer(utilisateur, 4);

        assertThat(utilisateur.enregistrerEchec(T0)).isTrue();
        assertThat(utilisateur.enregistrerEchec(T0)).isFalse();
    }
    @Test
    void un_compte_actif_peut_changer_de_mot_de_passe() {
        Utilisateur utilisateur = compteActifPourTest();

        utilisateur.remplacerMotDePasse("{argon2}nouvelle-empreinte");

        assertThat(utilisateur.getMotDePasseHache()).isEqualTo("{argon2}nouvelle-empreinte");
    }

    /** Un compte en attente d'activation reçoit son premier mot de passe par l'activation, pas autrement. */
    @Test
    void un_compte_non_active_ne_peut_pas_recevoir_de_mot_de_passe() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);

        assertThatThrownBy(() -> utilisateur.remplacerMotDePasse("{argon2}empreinte"))
            .isInstanceOf(IllegalStateException.class);
    }

    // US-07 : modification par l'administrateur et signalement des comptes inactifs

    @Test
    void un_responsable_de_residence_doit_etre_rattache_a_sa_residence() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);

        assertThatThrownBy(() -> utilisateur.modifier(Role.RESPONSABLE_RESIDENCE, " "))
            .isInstanceOf(IllegalArgumentException.class);
        utilisateur.modifier(Role.RESPONSABLE_RESIDENCE, " CLF ");
        assertThat(utilisateur.codeResidence()).contains("CLF");
    }

    @Test
    void un_autre_role_perd_le_rattachement_a_la_residence() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);
        utilisateur.modifier(Role.RESPONSABLE_RESIDENCE, "CLF");

        utilisateur.modifier(Role.GESTIONNAIRE, "CLF");

        assertThat(utilisateur.getRole()).isEqualTo(Role.GESTIONNAIRE);
        assertThat(utilisateur.codeResidence()).isEmpty();
    }

    @Test
    void un_compte_desactive_ne_se_modifie_plus() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);
        utilisateur.desactiver();

        assertThatThrownBy(() -> utilisateur.modifier(Role.ADMINISTRATEUR, null))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void un_compte_jamais_utilise_est_signale_90_jours_apres_son_activation() {
        Instant activation = Instant.parse("2027-01-01T09:00:00Z");
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);
        utilisateur.activer("{argon2}empreinte", "SECRET", activation);

        assertThat(utilisateur.estASignaler(activation.plus(Duration.ofDays(89)))).isFalse();
        assertThat(utilisateur.estASignaler(activation.plus(Duration.ofDays(90)))).isTrue();
        assertThat(utilisateur.joursSansConnexion(activation.plus(Duration.ofDays(90)))).contains(90L);
    }

    @Test
    void l_inactivite_se_compte_depuis_la_derniere_connexion() {
        Instant activation = Instant.parse("2027-01-01T09:00:00Z");
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);
        utilisateur.activer("{argon2}empreinte", "SECRET", activation);
        utilisateur.enregistrerConnexionReussie(1L, activation.plus(Duration.ofDays(60)));

        assertThat(utilisateur.joursSansConnexion(activation.plus(Duration.ofDays(100)))).contains(40L);
        assertThat(utilisateur.estASignaler(activation.plus(Duration.ofDays(100)))).isFalse();
    }

    @Test
    void un_compte_qui_n_est_pas_actif_n_est_pas_signale() {
        Utilisateur utilisateur = Utilisateur.creer(IDENTIFIANT, Role.GESTIONNAIRE);

        assertThat(utilisateur.joursSansConnexion(Instant.now())).isEmpty();
        assertThat(utilisateur.estASignaler(Instant.now().plus(Duration.ofDays(400)))).isFalse();
    }
}
