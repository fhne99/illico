package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.securite.domain.Role;

/**
 * US-07 : port d'envoi du lien d'activation à son titulaire (un mail, en pratique).
 * L'application ne sait pas comment le lien voyage ; elle sait seulement s'il est parti.
 */
public interface EnvoiLienActivation {

    /** @return faux si l'envoi a échoué : l'administrateur pourra renvoyer un lien */
    boolean envoyer(String destinataire, Role role, String jeton);
}
