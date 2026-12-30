package fr.kernelis.illico.securite.infrastructure;

import fr.kernelis.illico.securite.application.EnvoiLienActivation;
import fr.kernelis.illico.securite.domain.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * US-07 : adaptateur d'envoi du lien d'activation par mail (Mailpit en développement).
 * Le jeton est placé après le « # » de l'adresse : le navigateur ne l'envoie jamais au serveur,
 * il n'apparaît donc ni dans les journaux du serveur web, ni dans l'en-tête Referer.
 * Un envoi qui échoue ne fait pas échouer la création du compte : l'administrateur renverra un lien.
 */
public class LienActivationParMail implements EnvoiLienActivation {

    private static final Logger JOURNAL = LoggerFactory.getLogger(LienActivationParMail.class);

    private final JavaMailSender envoi;
    private final String adressePublique;

    public LienActivationParMail(JavaMailSender envoi, String adressePublique) {
        this.envoi = envoi;
        this.adressePublique = adressePublique.endsWith("/")
            ? adressePublique.substring(0, adressePublique.length() - 1) : adressePublique;
    }

    @Override
    public boolean envoyer(String destinataire, Role role, String jeton) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("illico@logis-estuaire.fr");
        message.setTo(destinataire);
        message.setSubject("[Illico] Activez votre compte");
        message.setText("""
            Bonjour,

            Un compte Illico vient d'être créé pour vous par l'administrateur de Logis de l'Estuaire (rôle : %s).

            Pour l'activer, ouvrez ce lien d'ici 7 jours :
            %s/activation#%s

            Vous y choisirez votre mot de passe et ajouterez Illico dans votre application d'authentification
            (Google Authenticator, Microsoft Authenticator...).

            Ce lien ne sert qu'une fois. Si vous n'attendiez pas ce message, ignorez-le.
            """.formatted(role.libelle(), adressePublique, jeton));
        try {
            envoi.send(message);
            return true;
        } catch (MailException e) {
            // Ni l'adresse ni le jeton dans le journal : seulement le fait que l'envoi a échoué
            JOURNAL.error("Le lien d'activation d'un compte n'a pas pu être envoyé", e);
            return false;
        }
    }
}
