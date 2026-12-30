package fr.kernelis.illico.prestataires.domain;

import java.util.List;
import java.util.UUID;

/**
 * Événement du domaine : le contrat d'un prestataire a pris fin. Le contexte Identité et accès l'écoute
 * pour désactiver les comptes de ses techniciens (US-08), sans que Prestataires connaisse les comptes.
 */
public record IntervenantDesactive(UUID intervenantId, List<String> identifiantsDesTechniciens) {

    public IntervenantDesactive {
        identifiantsDesTechniciens = List.copyOf(identifiantsDesTechniciens);
    }
}
