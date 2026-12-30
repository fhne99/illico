package fr.kernelis.illico.securite.config;

import fr.kernelis.illico.securite.domain.IdentifiantNormalise;
import fr.kernelis.illico.securite.domain.Role;
import fr.kernelis.illico.securite.domain.Totp;
import fr.kernelis.illico.securite.domain.Utilisateur;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Comptes de démonstration, créés au démarrage UNIQUEMENT avec le profil « dev ». Ils évitent de passer
 * par le parcours de création et d'activation (US-07) à chaque nouvelle base de développement.
 * Aucun mot de passe n'est écrit dans le code : un nouveau mot de passe aléatoire est généré à chaque démarrage
 * et affiché dans la console. Le secret du second facteur est conservé d'un démarrage à l'autre,
 * pour ne pas avoir à le ressaisir dans l'application d'authentification.
 */
@Component
@Profile("dev")
class CompteDeDemonstration implements ApplicationRunner {

    /**
     * Un compte par rôle doté d'écrans : le gestionnaire (demandes), l'administrateur (imports, prestataires)
     * et le responsable de résidence, rattaché au Clos Fleuri du fichier de test (cloisonnement, US-03).
     */
    static final Map<String, Role> COMPTES = Map.of(
        "demo@illico.local", Role.GESTIONNAIRE,
        "admin@illico.local", Role.ADMINISTRATEUR,
        "responsable@illico.local", Role.RESPONSABLE_RESIDENCE);

    /** Code du Clos Fleuri dans donnees-de-test/import : le responsable de démonstration en a la charge. */
    static final String RESIDENCE_DU_RESPONSABLE = "CLF";

    private static final Logger JOURNAL = LoggerFactory.getLogger(CompteDeDemonstration.class);

    private final UtilisateurRepository depot;
    private final PasswordEncoder encodeur;

    CompteDeDemonstration(UtilisateurRepository depot, PasswordEncoder encodeur) {
        this.depot = depot;
        this.encodeur = encodeur;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        COMPTES.forEach(this::preparer);
    }

    private void preparer(String identifiant, Role role) {
        String motDePasse = UUID.randomUUID().toString();
        Utilisateur compte = depot.findByIdentifiant(new IdentifiantNormalise(identifiant))
            .map(existant -> {
                existant.remplacerMotDePasse(encodeur.encode(motDePasse));
                return existant;
            })
            .orElseGet(() -> {
                Utilisateur nouveau = Utilisateur.creer(identifiant, role);
                nouveau.activer(encodeur.encode(motDePasse), Totp.genererSecret());
                return nouveau;
            });
        if (role == Role.RESPONSABLE_RESIDENCE) {
            compte.rattacherAResidence(RESIDENCE_DU_RESPONSABLE);
        }
        depot.save(compte);

        JOURNAL.warn("""

            ================ Compte de démonstration (profil dev uniquement) ================
              Identifiant  : {}   (rôle {})
              Mot de passe : {}   (nouveau à chaque démarrage)
              Clé du second facteur, à saisir une fois dans l'application d'authentification
              (Google Authenticator, Microsoft Authenticator...), type « basée sur l'heure » :
                {}
              Adresse d'enrôlement : otpauth://totp/Illico:{}?secret={}&issuer=Illico
            ==================================================================================
            """, identifiant, role, motDePasse, compte.getSecretTotp(), identifiant, compte.getSecretTotp());
    }
}
