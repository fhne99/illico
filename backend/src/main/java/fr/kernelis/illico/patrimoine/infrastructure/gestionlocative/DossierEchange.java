package fr.kernelis.illico.patrimoine.infrastructure.gestionlocative;

import fr.kernelis.illico.patrimoine.application.ExportGestionLocative;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Adaptateur (pattern Adapter) : l'éditeur dépose chaque nuit son export dans un dossier d'échange,
 * nommé export_patrimoine_AAAAMMJJ.csv. Le plus récent est retenu. Le dossier est en lecture seule
 * pour Illico : un fichier importé deux fois ne crée rien en double, il met seulement à jour.
 */
public class DossierEchange implements ExportGestionLocative {

    private static final Pattern NOM = Pattern.compile("export_patrimoine_\\d{8}\\.csv");

    private final Path dossier;

    public DossierEchange(Path dossier) {
        this.dossier = dossier;
    }

    @Override
    public Optional<FichierExport> dernierExport() {
        if (!Files.isDirectory(dossier)) {
            return Optional.empty();
        }
        try (Stream<Path> fichiers = Files.list(dossier)) {
            // AAAAMMJJ : l'ordre alphabétique des noms est l'ordre chronologique
            Optional<Path> dernier = fichiers
                .filter(Files::isRegularFile)
                .filter(chemin -> NOM.matcher(chemin.getFileName().toString()).matches())
                .max(Comparator.comparing(chemin -> chemin.getFileName().toString()));
            if (dernier.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(new FichierExport(dernier.get().getFileName().toString(),
                Files.readString(dernier.get(), StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new UncheckedIOException("Le dossier d'échange avec le logiciel de gestion locative est illisible", e);
        }
    }
}
