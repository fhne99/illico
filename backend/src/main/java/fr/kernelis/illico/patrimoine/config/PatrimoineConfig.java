package fr.kernelis.illico.patrimoine.config;

import fr.kernelis.illico.patrimoine.application.AlerteImport;
import fr.kernelis.illico.patrimoine.application.ExportGestionLocative;
import fr.kernelis.illico.patrimoine.infrastructure.AlerteImportParMail;
import fr.kernelis.illico.patrimoine.infrastructure.gestionlocative.DossierEchange;
import fr.kernelis.illico.patrimoine.infrastructure.gestionlocative.TraducteurExportCsv;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Branche les adaptateurs du contexte Patrimoine sur les ports de l'application, et active l'import planifié. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(ImportProprietes.class)
class PatrimoineConfig {

    @Bean
    TraducteurExportCsv traducteurExportCsv() {
        return new TraducteurExportCsv();
    }

    @Bean
    ExportGestionLocative exportGestionLocative(ImportProprietes proprietes) {
        return new DossierEchange(proprietes.dossier());
    }

    @Bean
    AlerteImport alerteImport(JavaMailSender envoi, ImportProprietes proprietes) {
        return new AlerteImportParMail(envoi, proprietes.alerteDestinataire());
    }
}
