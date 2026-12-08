package fr.kernelis.illico.demandes.api;

import fr.kernelis.illico.demandes.application.DemandeIntrouvableException;
import fr.kernelis.illico.demandes.domain.AucuneInterventionATraiterException;
import fr.kernelis.illico.demandes.domain.statut.TransitionInterditeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduit les refus du domaine en réponses HTTP, pour les contrôleurs du module demandes seulement.
 * Les messages du domaine sont rédigés pour l'utilisateur et ne révèlent rien de sensible.
 */
@RestControllerAdvice(basePackageClasses = DemandeController.class)
class ErreursDemandes {

    /** Une donnée refusée par une règle métier : la requête est à corriger. */
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail requeteRefusee(IllegalArgumentException refus) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, refus.getMessage());
    }

    @ExceptionHandler(DemandeIntrouvableException.class)
    ProblemDetail demandeIntrouvable(DemandeIntrouvableException introuvable) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, introuvable.getMessage());
    }

    /** L'action est valide, mais pas dans l'état actuel de la demande : conflit avec cet état. */
    @ExceptionHandler({TransitionInterditeException.class, AucuneInterventionATraiterException.class})
    ProblemDetail actionImpossibleMaintenant(IllegalStateException conflit) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, conflit.getMessage());
    }

    /** Deux personnes ont modifié la même demande en même temps : la seconde doit recharger (verrou optimiste). */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail modifieeEntreTemps(ObjectOptimisticLockingFailureException conflit) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
            "La demande a été modifiée entre-temps par quelqu'un d'autre : rechargez-la avant de recommencer.");
    }
}
