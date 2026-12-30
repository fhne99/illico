package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.securite.domain.Base32;
import fr.kernelis.illico.securite.domain.JetonActivation;
import fr.kernelis.illico.securite.domain.PolitiqueMotDePasse;
import fr.kernelis.illico.securite.domain.StatutCompte;
import fr.kernelis.illico.securite.domain.Totp;
import fr.kernelis.illico.securite.domain.Utilisateur;
import fr.kernelis.illico.securite.infrastructure.JetonActivationRepository;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-07 : le titulaire active son compte depuis son lien. Il choisit son mot de passe, ajoute la clé
 * du second facteur dans son application d'authentification et le prouve par un premier code.
 * Tant que les deux ne sont pas réussis, rien ne change : le lien reste valable.
 */
@Service
public class ActivationService {

    private final JetonActivationRepository jetons;
    private final UtilisateurRepository comptes;
    private final PasswordEncoder encodeur;
    private final Clock horloge;

    public ActivationService(JetonActivationRepository jetons, UtilisateurRepository comptes,
                             PasswordEncoder encodeur, Clock horloge) {
        this.jetons = jetons;
        this.comptes = comptes;
        this.encodeur = encodeur;
        this.horloge = horloge;
    }

    /** Ce dont la page d'activation a besoin : à qui est le compte, et la clé à ajouter dans l'application. */
    public record Invitation(String identifiant, String roleLibelle, String cleSecondFacteur,
                             String adresseEnrolement) {
    }

    @Transactional(readOnly = true)
    public Invitation consulter(String jeton) {
        Activation activation = valide(jeton);
        Utilisateur compte = activation.compte();
        String identifiant = compte.getIdentifiant().valeur();
        String secret = activation.jeton().getSecretTotpPropose();
        String adresse = "otpauth://totp/Illico:" + URLEncoder.encode(identifiant, StandardCharsets.UTF_8)
            + "?secret=" + secret + "&issuer=Illico";
        return new Invitation(identifiant, compte.getRole().libelle(), secret, adresse);
    }

    /**
     * @throws IllegalArgumentException si le mot de passe ne respecte pas les règles ou si le code est faux :
     *                                  le lien reste valable, le titulaire corrige et recommence
     */
    @Transactional
    public void activer(String jeton, String motDePasse, String code) {
        Activation activation = valide(jeton);
        Utilisateur compte = activation.compte();
        PolitiqueMotDePasse.verifier(motDePasse, compte.getIdentifiant());
        Instant maintenant = horloge.instant();
        String secret = activation.jeton().getSecretTotpPropose();
        if (Totp.verifier(Base32.decoder(secret), code, maintenant, null).isEmpty()) {
            throw new IllegalArgumentException("Ce code ne correspond pas : vérifiez que la clé a bien été ajoutée "
                + "dans votre application, puis saisissez le code qu'elle affiche maintenant.");
        }
        compte.activer(encodeur.encode(motDePasse), secret, maintenant);
        activation.jeton().utiliser(maintenant);
        comptes.save(compte);
        jetons.save(activation.jeton());
    }

    private record Activation(JetonActivation jeton, Utilisateur compte) {
    }

    private Activation valide(String jeton) {
        if (jeton == null || jeton.isBlank() || jeton.length() > 100) {
            throw new LienActivationInvalideException();
        }
        Instant maintenant = horloge.instant();
        return jetons.findByEmpreinte(Jetons.empreinte(jeton))
            .filter(trouve -> trouve.estUtilisable(maintenant))
            .flatMap(trouve -> comptes.findById(trouve.getUtilisateurId())
                .filter(compte -> compte.getStatut() == StatutCompte.EN_ATTENTE_ACTIVATION)
                .map(compte -> new Activation(trouve, compte)))
            .orElseThrow(LienActivationInvalideException::new);
    }
}
