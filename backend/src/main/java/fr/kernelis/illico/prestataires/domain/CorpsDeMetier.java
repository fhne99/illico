package fr.kernelis.illico.prestataires.domain;

/**
 * Métier qu'un intervenant exerce. Le contexte Prestataires a sa propre liste, avec les mêmes codes que le
 * contexte Traitement des demandes : chaque bounded context garde son modèle, et l'affectation d'une
 * intervention (US-23) fera le lien par le code, sans qu'un module dépende de l'autre.
 */
public enum CorpsDeMetier {
    PLOMBIER,
    CHAUFFAGISTE,
    ELECTRICIEN,
    MENUISIER,
    SERRURIER,
    PLAQUISTE,
    PEINTRE,
    ASCENSORISTE,
    DESINSECTISEUR,
    MULTI_SERVICES
}
