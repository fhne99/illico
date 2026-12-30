package fr.kernelis.illico.prestataires.infrastructure;

import fr.kernelis.illico.prestataires.domain.Intervenant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Dépôt de l'agrégat Intervenant : les techniciens sont chargés et enregistrés avec leur intervenant. */
public interface IntervenantRepository extends JpaRepository<Intervenant, UUID> {

    /** La régie d'abord, puis les prestataires actifs, puis ceux dont le contrat a pris fin ; par nom. */
    @Query("select i from Intervenant i order by i.type desc, i.actif desc, lower(i.nom)")
    List<Intervenant> findAllPourLAdministration();

    boolean existsByNomIgnoreCase(String nom);

    boolean existsByNomIgnoreCaseAndIdNot(String nom, UUID id);

    /** Un technicien n'appartient qu'à un seul intervenant (US-08). */
    @Query("select count(t) > 0 from Intervenant i join i.techniciens t where t.identifiant = :identifiant")
    boolean technicienDejaRattache(String identifiant);

    /** L'intervenant actif auquel le technicien est rattaché. */
    @Query("select i.id from Intervenant i join i.techniciens t where t.identifiant = :identifiant and i.actif = true")
    Optional<UUID> intervenantActifDuTechnicien(String identifiant);
}
