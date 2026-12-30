package fr.kernelis.illico.securite.api;

import fr.kernelis.illico.securite.application.CompteIntrouvableException;
import fr.kernelis.illico.securite.application.LienActivationInvalideException;
import fr.kernelis.illico.securite.application.OperationSurCompteRefuseeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** US-07 : traduit les refus de la gestion des comptes et de l'activation en réponses Problem Details. */
@RestControllerAdvice(assignableTypes = {CompteController.class, ActivationController.class})
class ErreursComptes {

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail refusee(IllegalArgumentException refus) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, refus.getMessage());
    }

    @ExceptionHandler(CompteIntrouvableException.class)
    ProblemDetail introuvable(CompteIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({OperationSurCompteRefuseeException.class, IllegalStateException.class})
    ProblemDetail conflit(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    /** 410 : le lien a existé peut-être, mais il n'est plus utilisable. */
    @ExceptionHandler(LienActivationInvalideException.class)
    ProblemDetail lienPerime(LienActivationInvalideException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.GONE, e.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail concurrente(ObjectOptimisticLockingFailureException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
            "Ce compte vient d'être modifié par quelqu'un d'autre : rechargez la page.");
    }
}
