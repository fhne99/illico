package fr.kernelis.illico.rgpd.api;

import fr.kernelis.illico.patrimoine.application.LocataireIntrouvableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** US-05 : traduit les refus en réponses Problem Details, rédigées pour l'administrateur. */
@RestControllerAdvice(assignableTypes = LocataireController.class)
class ErreursDroits {

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail refusee(IllegalArgumentException refus) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, refus.getMessage());
    }

    @ExceptionHandler(LocataireIntrouvableException.class)
    ProblemDetail introuvable(LocataireIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** Un locataire encore en place : l'effacement n'est pas possible tant que son bail court. */
    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail impossibleMaintenant(IllegalStateException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
