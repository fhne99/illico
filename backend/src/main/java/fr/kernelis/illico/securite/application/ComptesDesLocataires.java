package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.securite.domain.IdentifiantNormalise;
import fr.kernelis.illico.securite.domain.Role;
import fr.kernelis.illico.securite.domain.Utilisateur;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-05 : le compte Illico d'un locataire, retrouvé par son adresse électronique. Seuls les comptes
 * de rôle locataire sont concernés : l'adresse d'un agent ne peut pas être effacée par ce biais.
 */
@Service
public class ComptesDesLocataires {

    private final UtilisateurRepository comptes;
    private final Clock horloge;

    public ComptesDesLocataires(UtilisateurRepository comptes, Clock horloge) {
        this.comptes = comptes;
        this.horloge = horloge;
    }

    @Transactional(readOnly = true)
    public Optional<CompteVue> compte(String email) {
        return trouver(email).map(compte -> CompteVue.de(compte, horloge.instant()));
    }

    /** Supprime le compte du locataire et ses liens d'activation ; indique s'il en avait un. */
    @Transactional
    public boolean supprimer(String email) {
        Optional<Utilisateur> compte = trouver(email);
        compte.ifPresent(comptes::delete);
        return compte.isPresent();
    }

    private Optional<Utilisateur> trouver(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return comptes.findByIdentifiant(new IdentifiantNormalise(email))
            .filter(compte -> compte.getRole() == Role.LOCATAIRE);
    }
}
