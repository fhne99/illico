package fr.kernelis.illico.securite.config;

import fr.kernelis.illico.securite.application.EnvoiLienActivation;
import fr.kernelis.illico.securite.infrastructure.LienActivationParMail;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

/** US-07 : branche l'envoi du lien d'activation par mail sur son port. */
@Configuration(proxyBeanMethods = false)
class ComptesConfig {

    @Bean
    EnvoiLienActivation envoiLienActivation(JavaMailSender envoi,
                                            @Value("${illico.adresse-publique}") String adressePublique) {
        return new LienActivationParMail(envoi, adressePublique);
    }
}
