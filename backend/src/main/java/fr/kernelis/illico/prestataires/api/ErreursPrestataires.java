package fr.kernelis.illico.prestataires.api;

import fr.kernelis.illico.prestataires.application.IntervenantIntrouvableException;
import fr.kernelis.illico.prestataires.domain.ActionInterditeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les erreurs du contexte Prestataires en réponses Problem Details, sans trace technique. */
@RestControllerAdvice(basePackageClasses = IntervenantController.class)
class ErreursPrestataires {

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail refusee(IllegalArgumentException refus) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, refus.getMessage());
    }

    @ExceptionHandler(IntervenantIntrouvableException.class)
    ProblemDetail introuvable(IntervenantIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Cet intervenant n'existe pas");
    }

    @ExceptionHandler(ActionInterditeException.class)
    ProblemDetail interdite(ActionInterditeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail concurrente(ObjectOptimisticLockingFailureException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
            "Cet intervenant vient d'être modifié par quelqu'un d'autre : rechargez la page");
    }
}
