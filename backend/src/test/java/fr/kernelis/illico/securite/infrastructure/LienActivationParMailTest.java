package fr.kernelis.illico.securite.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import fr.kernelis.illico.securite.domain.Role;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class LienActivationParMailTest {

    private final JavaMailSender envoi = mock(JavaMailSender.class);
    private final LienActivationParMail adaptateur = new LienActivationParMail(envoi, "https://illico.logis-estuaire.fr/");

    @Test
    void le_jeton_voyage_apres_le_diese_pour_ne_jamais_atteindre_le_serveur() {
        boolean envoye = adaptateur.envoyer("julie.morel@logis-estuaire.fr", Role.GESTIONNAIRE, "jeton-secret");

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(envoi).send(message.capture());
        assertThat(envoye).isTrue();
        assertThat(message.getValue().getTo()).containsExactly("julie.morel@logis-estuaire.fr");
        assertThat(message.getValue().getText())
            .contains("https://illico.logis-estuaire.fr/activation#jeton-secret")
            .contains("Gestionnaire")
            .contains("7 jours");
    }

    @Test
    void un_envoi_qui_echoue_est_signale_sans_faire_echouer_la_creation() {
        doThrow(new MailSendException("serveur injoignable")).when(envoi).send(any(SimpleMailMessage.class));

        assertThat(adaptateur.envoyer("julie.morel@logis-estuaire.fr", Role.GESTIONNAIRE, "jeton")).isFalse();
    }
}
