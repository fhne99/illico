package fr.kernelis.illico.patrimoine.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Point d'entrée des imports : la planification nocturne et le lancement à la demande de l'administrateur
 * passent par ici, et reçoivent le rapport sous la forme que l'API présente.
 */
@Service
public class LancementImport {

    private final ImportPatrimoineService importation;

    public LancementImport(ImportPatrimoineService importation) {
        this.importation = importation;
    }

    @Transactional
    public RapportImportVue lancer() {
        return RapportImportVue.de(importation.importer());
    }
}
