package fr.kernelis.illico.demandes.infrastructure;

import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Dépôt de l'agrégat Demande : un dépôt par agrégat, aucun pour les interventions, chargées avec leur demande. */
public interface DemandeRepository extends JpaRepository<Demande, UUID> {

    Optional<Demande> findByNumero(NumeroDemande numero);

    /** Prochaine valeur de la séquence des numéros de demande (migration V3). */
    @Query(value = "SELECT nextval('demande_numero_seq')", nativeQuery = true)
    long prochaineSequence();
}
