package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.prestataires.domain.IntervenantDesactive;
import fr.kernelis.illico.securite.domain.IdentifiantNormalise;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * US-08 (pattern Observer) : quand le contrat d'un prestataire prend fin, les comptes de ses techniciens
 * sont désactivés. L'écoute est synchrone, dans la transaction de la désactivation : l'entreprise et
 * ses comptes sont désactivés ensemble, ou pas du tout. Un technicien sans compte (US-07) est ignoré.
 */
@Component
class DesactivationDesTechniciens {

    private final UtilisateurRepository comptes;

    DesactivationDesTechniciens(UtilisateurRepository comptes) {
        this.comptes = comptes;
    }

    @EventListener
    void quandUnIntervenantEstDesactive(IntervenantDesactive evenement) {
        evenement.identifiantsDesTechniciens().forEach(identifiant ->
            comptes.findByIdentifiant(new IdentifiantNormalise(identifiant)).ifPresent(compte -> {
                compte.desactiver();
                comptes.save(compte);
            }));
    }
}
