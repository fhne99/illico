package fr.kernelis.illico.patrimoine.infrastructure;

import fr.kernelis.illico.patrimoine.domain.Locataire;
import fr.kernelis.illico.patrimoine.domain.Logement;
import fr.kernelis.illico.patrimoine.domain.StatutLocataire;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LocataireRepository extends JpaRepository<Locataire, UUID> {

    Optional<Locataire> findByCode(String code);

    /** Le titulaire en place d'un logement : il n'y en a qu'un, garanti par un index unique (migration V5). */
    Optional<Locataire> findByLogementAndStatut(Logement logement, StatutLocataire statut);

    Optional<Locataire> findFirstByEmailIgnoreCaseAndStatut(String email, StatutLocataire statut);

    /** US-05 : recherche par nom, prénom ou code, sans tenir compte de la casse. */
    @Query("""
        select l from Locataire l
        where lower(l.nom) like :motif escape '\\' or lower(l.prenom) like :motif escape '\\'
           or lower(l.code) like :motif escape '\\'
        order by l.nom, l.prenom, l.code""")
    List<Locataire> rechercher(@Param("motif") String motif, Pageable page);
}
