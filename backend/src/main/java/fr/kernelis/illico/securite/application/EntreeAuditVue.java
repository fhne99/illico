package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.securite.domain.EntreeAudit;
import java.time.Instant;

/** Une ligne du journal d'audit, telle que l'administrateur la lit. */
public record EntreeAuditVue(
    Instant survenueLe,
    String auteur,
    String auteurRole,
    String action,
    String actionLibelle,
    String objetType,
    String objetReference) {

    static EntreeAuditVue de(EntreeAudit entree) {
        return new EntreeAuditVue(
            entree.getSurvenueLe(),
            entree.getAuteurIdentifiant(),
            entree.getAuteurRole() == null ? null : entree.getAuteurRole().name(),
            entree.getAction().name(),
            entree.getAction().libelle(),
            entree.getObjetType(),
            entree.getObjetReference());
    }
}
