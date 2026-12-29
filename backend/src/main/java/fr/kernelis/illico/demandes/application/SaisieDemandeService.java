package fr.kernelis.illico.demandes.application;

import fr.kernelis.illico.demandes.domain.Canal;
import fr.kernelis.illico.demandes.domain.Demande;
import fr.kernelis.illico.demandes.domain.NumeroDemande;
import fr.kernelis.illico.demandes.domain.Signalement;
import fr.kernelis.illico.demandes.domain.echeance.CalculEcheance;
import fr.kernelis.illico.demandes.infrastructure.DemandeRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cas d'usage de la saisie d'une demande.
 * C'est ici, et non dans le domaine, que l'on lit l'horloge et attribue le numéro.
 */
@Service
public class SaisieDemandeService {

    /** Le numéro porte l'année de saisie à Paris : une demande du 31 décembre à 23 h 30 reste de l'année en cours. */
    private static final ZoneId FUSEAU = ZoneId.of("Europe/Paris");

    private final DemandeRepository depot;
    private final EnregistrementDemande enregistrement;
    private final CalculEcheance calcul;
    private final Clock horloge;

    SaisieDemandeService(DemandeRepository depot, EnregistrementDemande enregistrement, CalculEcheance calcul,
                                Clock horloge) {
        this.depot = depot;
        this.enregistrement = enregistrement;
        this.calcul = calcul;
        this.horloge = horloge;
    }

    /** US-11 : un gestionnaire saisit une demande pour le compte d'un locataire qui a appelé ou s'est déplacé. */
    @Transactional
    public DemandeVue saisirPourLeCompte(Signalement signalement, Canal canal) {
        Instant maintenant = horloge.instant();
        Demande demande = Demande.saisirPourLeCompte(prochainNumero(maintenant), signalement, canal, calcul, maintenant);
        return DemandeVue.de(enregistrement.enregistrer(demande));
    }

    private NumeroDemande prochainNumero(Instant maintenant) {
        int annee = maintenant.atZone(FUSEAU).getYear();
        return new NumeroDemande(annee, Math.toIntExact(depot.prochaineSequence()));
    }
}
