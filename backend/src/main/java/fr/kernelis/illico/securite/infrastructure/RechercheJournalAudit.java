package fr.kernelis.illico.securite.infrastructure;

import fr.kernelis.illico.securite.domain.EntreeAudit;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Recherche dans le journal d'audit ; chaque critère est facultatif. */
public interface RechercheJournalAudit {

    /**
     * @param depuis     première date incluse, ou null
     * @param jusqua     date exclue, ou null
     * @param auteur     partie de l'identifiant de l'auteur, sans tenir compte de la casse, ou null
     * @param reference  référence exacte de l'objet (numéro de demande), ou null
     */
    Page<EntreeAudit> rechercher(Instant depuis, Instant jusqua, String auteur, String reference, Pageable page);
}
