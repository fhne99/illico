package fr.kernelis.illico.demandes.application;

import java.util.List;

/** Une page du tableau des demandes, sans exposer la classe Page de Spring Data dans l'API. */
public record PageDemandes(List<DemandeResume> demandes, int page, int nombreDePages, long nombreDeDemandes) {
}
