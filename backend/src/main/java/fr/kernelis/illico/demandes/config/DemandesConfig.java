package fr.kernelis.illico.demandes.config;

import fr.kernelis.illico.demandes.domain.echeance.CalculEcheance;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Branche les services du domaine, écrits sans Spring, dans le conteneur d'injection. */
@Configuration(proxyBeanMethods = false)
class DemandesConfig {

    /** Les règles de délai du contrat d'entretien actuel ; une seule instance pour toute l'application. */
    @Bean
    CalculEcheance calculEcheance() {
        return CalculEcheance.parDefaut();
    }
}
