package fr.kernelis.illico.patrimoine.domain.importation;

/**
 * Une ligne de l'export écartée, et pourquoi. Le motif nomme la colonne en cause, jamais sa valeur :
 * le rapport d'import ne recopie aucune donnée personnelle.
 */
public record Anomalie(int numeroLigne, String motif) {
}
