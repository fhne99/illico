package fr.kernelis.illico.securite.application;

import java.util.List;

/** Une page du journal d'audit, et de quoi naviguer entre les pages. */
public record PageJournalAudit(List<EntreeAuditVue> entrees, int page, int nombreDePages, long nombreDEntrees) {
}
