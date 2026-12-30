package fr.kernelis.illico.securite.application;

/**
 * US-07 : lien inconnu, déjà utilisé, remplacé ou expiré. Le message est le même dans tous les cas :
 * il ne révèle rien du compte, et indique la seule chose à faire.
 */
public class LienActivationInvalideException extends RuntimeException {

    public LienActivationInvalideException() {
        super("Ce lien d'activation n'est plus valable : demandez-en un nouveau à votre administrateur.");
    }
}
