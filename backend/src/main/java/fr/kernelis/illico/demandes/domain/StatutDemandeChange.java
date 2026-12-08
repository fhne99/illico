package fr.kernelis.illico.demandes.domain;

import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import java.time.Instant;

/**
 * Événement du domaine, publié quand le statut d'une demande change.
 * Pattern Observer : la demande ne sait pas qui l'écoute ; le module de notifications s'y abonnera.
 */
public record StatutDemandeChange(NumeroDemande numero, StatutDemande ancien, StatutDemande nouveau,
                                  Instant survenuLe) {
}
