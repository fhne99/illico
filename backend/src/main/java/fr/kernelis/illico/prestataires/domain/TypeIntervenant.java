package fr.kernelis.illico.prestataires.domain;

/** Un intervenant est la régie du bailleur, ou une entreprise prestataire sous contrat. */
public enum TypeIntervenant {
    /** Les techniciens salariés du bailleur. Il n'y a qu'une régie. */
    REGIE,
    /** Une entreprise extérieure, sous contrat avec le bailleur. */
    PRESTATAIRE
}
