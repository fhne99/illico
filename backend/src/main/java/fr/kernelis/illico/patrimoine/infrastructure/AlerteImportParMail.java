package fr.kernelis.illico.patrimoine.infrastructure;

import fr.kernelis.illico.patrimoine.application.AlerteImport;
import fr.kernelis.illico.patrimoine.domain.importation.RapportImport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Adaptateur d'alerte par mail (Mailpit en développement). Le message ne contient aucune donnée personnelle :
 * l'issue, le motif et les compteurs ; le détail des lignes est dans le rapport, réservé à l'administrateur.
 * Une alerte qui ne part pas ne doit pas faire échouer l'import : elle est seulement journalisée,
 * et l'erreur remonte à Sentry par le journal.
 */
public class AlerteImportParMail implements AlerteImport {

    private static final Logger JOURNAL = LoggerFactory.getLogger(AlerteImportParMail.class);

    private final JavaMailSender envoi;
    private final String destinataire;

    public AlerteImportParMail(JavaMailSender envoi, String destinataire) {
        this.envoi = envoi;
        this.destinataire = destinataire;
    }

    @Override
    public void signaler(RapportImport rapport) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("illico@logis-estuaire.fr");
        message.setTo(destinataire);
        message.setSubject("[Illico] Import du patrimoine : " + rapport.getStatut().libelle().toLowerCase());
        message.setText("""
            L'import du patrimoine n'a modifié aucune donnée.

            Issue : %s
            Motif : %s
            Fichier : %s
            Lignes lues : %d, dont %d en anomalie.

            Le détail est dans Illico, rubrique Imports. Le patrimoine de la veille reste en service.
            """.formatted(rapport.getStatut().libelle(), rapport.getMotif(),
            rapport.getFichier() == null ? "aucun" : rapport.getFichier(),
            rapport.getLignesLues(), rapport.getLignesRejetees()));
        try {
            envoi.send(message);
        } catch (MailException e) {
            JOURNAL.error("L'alerte d'import n'a pas pu être envoyée ({})", rapport.getStatut(), e);
        }
    }
}
