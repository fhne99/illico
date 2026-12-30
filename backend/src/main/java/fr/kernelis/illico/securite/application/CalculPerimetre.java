package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.patrimoine.application.ConsultationPatrimoine;
import fr.kernelis.illico.prestataires.application.GestionIntervenantsService;
import fr.kernelis.illico.securite.domain.Perimetre;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-03 : calcule le périmètre du compte connecté, à chaque requête, pour qu'un changement
 * (départ d'un locataire, fin d'un contrat, nouvelle résidence) s'applique aussitôt.
 * <ul>
 *   <li>gestionnaire : tout le patrimoine ;</li>
 *   <li>responsable de résidence : sa résidence, désignée par son code sur le compte ;</li>
 *   <li>technicien : son entreprise, ou la régie, d'après le contexte Prestataires ;</li>
 *   <li>locataire : le logement dont il est titulaire, d'après l'import du patrimoine ;</li>
 *   <li>tout autre cas : rien.</li>
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class CalculPerimetre {

    private final UtilisateurRepository comptes;
    private final ConsultationPatrimoine patrimoine;
    private final GestionIntervenantsService intervenants;

    public CalculPerimetre(UtilisateurRepository comptes, ConsultationPatrimoine patrimoine,
                           GestionIntervenantsService intervenants) {
        this.comptes = comptes;
        this.patrimoine = patrimoine;
        this.intervenants = intervenants;
    }

    public Perimetre de(UtilisateurConnecte compte) {
        if (compte == null) {
            return Perimetre.AUCUN;
        }
        return switch (compte.role()) {
            case GESTIONNAIRE -> Perimetre.TOUT;
            case RESPONSABLE_RESIDENCE -> comptes.findById(compte.id())
                .flatMap(utilisateur -> utilisateur.codeResidence())
                .flatMap(patrimoine::residence)
                .<Perimetre>map(residence -> new Perimetre.Residence(residence.id(), residence.logements()))
                .orElse(Perimetre.AUCUN);
            case TECHNICIEN -> intervenants.intervenantDuTechnicien(compte.identifiant())
                .<Perimetre>map(Perimetre.Entreprise::new)
                .orElse(Perimetre.AUCUN);
            case LOCATAIRE -> patrimoine.logementDuLocataire(compte.identifiant())
                .<Perimetre>map(Perimetre.Logement::new)
                .orElse(Perimetre.AUCUN);
            default -> Perimetre.AUCUN;
        };
    }
}
