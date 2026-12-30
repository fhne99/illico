package fr.kernelis.illico.demandes.infrastructure;

import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.Intervention;
import fr.kernelis.illico.demandes.domain.statut.StatutDemande;
import fr.kernelis.illico.securite.domain.Perimetre;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * US-03 : traduit un périmètre en critère de recherche, pour que la base ne renvoie que ce que le compte
 * a le droit de voir. Le filtrage se fait dans la requête, jamais après coup en mémoire : la pagination
 * et le nombre de demandes restent justes.
 */
public final class DemandesDuPerimetre {

    private DemandesDuPerimetre() {
    }

    public static Specification<Demande> dans(Perimetre perimetre) {
        return switch (perimetre) {
            case Perimetre.Tout tout -> (racine, requete, criteres) -> criteres.conjunction();
            case Perimetre.Aucun aucun -> (racine, requete, criteres) -> criteres.disjunction();
            case Perimetre.Logement logement ->
                (racine, requete, criteres) -> criteres.equal(racine.get("logementId"), logement.logementId());
            case Perimetre.Residence residence -> (racine, requete, criteres) -> residence.logements().isEmpty()
                ? criteres.equal(racine.get("residenceId"), residence.residenceId())
                : criteres.or(
                    criteres.equal(racine.get("residenceId"), residence.residenceId()),
                    racine.get("logementId").in(residence.logements()));
            case Perimetre.Entreprise entreprise -> (racine, requete, criteres) -> {
                // Les demandes dont au moins une intervention est affectée à l'entreprise
                Subquery<UUID> affectees = requete.subquery(UUID.class);
                Root<Demande> demande = affectees.from(Demande.class);
                Join<Demande, Intervention> intervention = demande.join("interventions");
                affectees.select(demande.get("id"))
                    .where(criteres.equal(intervention.get("intervenantId"), entreprise.intervenantId()));
                return racine.get("id").in(affectees);
            };
        };
    }

    public static Specification<Demande> deStatut(StatutDemande statut) {
        return (racine, requete, criteres) -> criteres.equal(racine.get("statut"), statut);
    }
}
