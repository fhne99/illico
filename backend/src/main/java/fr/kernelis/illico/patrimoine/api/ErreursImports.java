package fr.kernelis.illico.patrimoine.api;

import fr.kernelis.illico.patrimoine.application.RapportIntrouvableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les erreurs du contexte Patrimoine en réponses Problem Details, sans trace technique. */
@RestControllerAdvice(basePackageClasses = ImportController.class)
class ErreursImports {

    @ExceptionHandler(RapportIntrouvableException.class)
    ProblemDetail introuvable(RapportIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Ce rapport d'import n'existe pas");
    }
}
