package fr.kernelis.illico.patrimoine.config;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Réglages de l'import (application.yaml, section illico.import) : le dossier d'échange avec l'éditeur,
 * l'horaire de l'import nocturne et le destinataire des alertes.
 */
@ConfigurationProperties(prefix = "illico.import")
public record ImportProprietes(Path dossier, String horaire, String alerteDestinataire) {
}
