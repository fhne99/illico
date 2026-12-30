package fr.kernelis.illico.securite.infrastructure;

import fr.kernelis.illico.securite.domain.EntreeAudit;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * US-04 : le journal d'audit, en ajout seul. Volontairement sans les méthodes habituelles d'un dépôt
 * (ni modification, ni suppression d'une entrée choisie) : on ajoute, on recherche, et l'on purge
 * les entrées expirées. La base refuse de toute façon le reste (migration V8).
 */
public interface EntreeAuditRepository extends Repository<EntreeAudit, UUID>, RechercheJournalAudit {

    EntreeAudit save(EntreeAudit entree);

    long count();

    /** Purge : supprime les entrées antérieures à la limite et renvoie leur nombre. */
    @Modifying
    @Query("delete from EntreeAudit e where e.survenueLe < :limite")
    int supprimerAnterieuresA(@Param("limite") Instant limite);
}
