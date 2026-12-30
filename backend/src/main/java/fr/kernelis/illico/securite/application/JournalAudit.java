package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.securite.domain.ActionAuditee;
import fr.kernelis.illico.securite.domain.EntreeAudit;
import fr.kernelis.illico.securite.infrastructure.EntreeAuditRepository;
import java.time.Clock;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-04 : trace une consultation de données personnelles ou une modification, au nom du compte connecté.
 * <p>
 * La trace est écrite dans la transaction de l'action ({@link Propagation#MANDATORY} l'impose) :
 * une action annulée ne laisse pas de trace, et une action ne peut pas réussir sans la sienne.
 * L'auteur est lu dans la session : un service n'a pas à le transmettre, et ne peut pas le falsifier.
 */
@Component
public class JournalAudit {

    private final EntreeAuditRepository depot;
    private final Clock horloge;

    public JournalAudit(EntreeAuditRepository depot, Clock horloge) {
        this.depot = depot;
        this.horloge = horloge;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void tracer(ActionAuditee action, String objetType, String objetReference) {
        Authentication session = SecurityContextHolder.getContext().getAuthentication();
        EntreeAudit entree = session != null && session.getPrincipal() instanceof UtilisateurConnecte compte
            ? EntreeAudit.par(compte.id(), compte.identifiant(), compte.role(), action, objetType, objetReference,
                horloge.instant())
            : EntreeAudit.parLeSysteme(action, objetType, objetReference, horloge.instant());
        depot.save(entree);
    }
}
