package fr.kernelis.illico.securite;

import fr.kernelis.illico.securite.domain.Role;
import fr.kernelis.illico.securite.domain.Totp;
import fr.kernelis.illico.securite.domain.Utilisateur;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Fabrique de comptes déjà actifs, pour les tests qui n'ont pas à passer par le parcours d'activation (US-07). */
public final class FabriqueDeComptes {

    public static final String MOT_DE_PASSE = "un mot de passe long et memorable";

    private FabriqueDeComptes() {
    }

    public static Utilisateur compteActif(String identifiant, PasswordEncoder encodeur) {
        return compteActif(identifiant, Role.GESTIONNAIRE, encodeur);
    }

    public static Utilisateur compteActif(String identifiant, Role role, PasswordEncoder encodeur) {
        Utilisateur utilisateur = Utilisateur.creer(identifiant, role);
        utilisateur.activer(encodeur.encode(MOT_DE_PASSE), Totp.genererSecret());
        return utilisateur;
    }
}
