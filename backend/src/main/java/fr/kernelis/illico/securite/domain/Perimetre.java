package fr.kernelis.illico.securite.domain;

import java.util.Set;
import java.util.UUID;

/**
 * US-03 : ce qu'un compte a le droit de voir. Calculé à chaque requête à partir du compte connecté,
 * il est transmis explicitement aux services, qui filtrent les listes et refusent le reste.
 * Ce qui est hors du périmètre n'existe pas pour le compte : l'API répond 404, jamais 403.
 */
public sealed interface Perimetre {

    /** Le gestionnaire voit tout le patrimoine. */
    Perimetre TOUT = new Tout();

    /** Un compte sans rattachement ne voit rien. */
    Perimetre AUCUN = new Aucun();

    record Tout() implements Perimetre {
    }

    record Aucun() implements Perimetre {
    }

    /** Responsable de résidence : les parties communes de sa résidence et ses logements. */
    record Residence(UUID residenceId, Set<UUID> logements) implements Perimetre {
        public Residence {
            logements = Set.copyOf(logements);
        }
    }

    /** Technicien : les demandes dont une intervention est affectée à son entreprise, ou à la régie. */
    record Entreprise(UUID intervenantId) implements Perimetre {
    }

    /** Locataire : les demandes de son logement. */
    record Logement(UUID logementId) implements Perimetre {
    }
}
