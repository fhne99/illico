package fr.kernelis.illico.demandes.infrastructure;

import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/** Dépôt de l'agrégat Demande : un dépôt par agrégat, aucun pour les interventions, chargées avec leur demande. */
public interface DemandeRepository extends JpaRepository<Demande, UUID>, JpaSpecificationExecutor<Demande> {

    Optional<Demande> findByNumero(NumeroDemande numero);

    /** US-05 : les demandes rattachées à un locataire. */
    List<Demande> findByLocataireId(UUID locataireId);

    Page<Demande> findByStatut(StatutDemande statut, Pageable page);

    /** Prochaine valeur de la séquence des numéros de demande (migration V3). */
    @Query(value = "SELECT nextval('demande_numero_seq')", nativeQuery = true)
    long prochaineSequence();
}
