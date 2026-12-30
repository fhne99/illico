package fr.kernelis.illico.securite.api;

import fr.kernelis.illico.securite.application.ActivationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * US-07 : activation d'un compte depuis son lien, sans session. Deux appels POST plutôt qu'un GET
 * pour l'invitation : le jeton reste hors des adresses, donc hors des journaux.
 */
@RestController
@RequestMapping("/api/activation")
class ActivationController {

    private final ActivationService activation;

    ActivationController(ActivationService activation) {
        this.activation = activation;
    }

    @PostMapping("/invitation")
    ActivationService.Invitation invitation(@Valid @RequestBody InvitationRequete requete) {
        return activation.consulter(requete.jeton());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void activer(@Valid @RequestBody ActivationRequete requete) {
        activation.activer(requete.jeton(), requete.motDePasse(), requete.code());
    }
}
