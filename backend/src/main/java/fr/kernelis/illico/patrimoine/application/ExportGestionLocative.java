package fr.kernelis.illico.patrimoine.application;

import java.util.Optional;

/**
 * Port vers le logiciel de gestion locative : où trouver son dernier export.
 * L'application ne sait pas d'où vient le fichier (dossier d'échange, SFTP…) ; un adaptateur le sait (ADR-0002).
 */
public interface ExportGestionLocative {

    Optional<FichierExport> dernierExport();

    /** Un export déposé par l'éditeur : son nom, pour le rapport, et son contenu texte. */
    record FichierExport(String nom, String contenu) {
    }
}
