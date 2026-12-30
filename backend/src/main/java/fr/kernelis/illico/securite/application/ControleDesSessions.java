package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.securite.domain.StatutCompte;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-07, critère 2 : une session ouverte ne survit pas à la désactivation de son compte, ni à un changement
 * de rôle. Vérifié à chaque requête : une lecture par clé primaire, négligeable à l'échelle d'Illico.
 */
@Service
public class ControleDesSessions {

    private final UtilisateurRepository comptes;

    public ControleDesSessions(UtilisateurRepository comptes) {
        this.comptes = comptes;
    }

    @Transactional(readOnly = true)
    public boolean resteValide(UtilisateurConnecte session) {
        return comptes.findById(session.id())
            .filter(compte -> compte.getStatut() == StatutCompte.ACTIF && compte.getRole() == session.role())
            .isPresent();
    }
}
