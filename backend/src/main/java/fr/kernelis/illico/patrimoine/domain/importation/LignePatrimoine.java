package fr.kernelis.illico.patrimoine.domain.importation;

import fr.kernelis.illico.patrimoine.domain.Adresse;
import fr.kernelis.illico.patrimoine.domain.CodeExterne;
import fr.kernelis.illico.patrimoine.domain.Coordonnees;
import fr.kernelis.illico.patrimoine.domain.Emplacement;
import fr.kernelis.illico.patrimoine.domain.TypeLogement;
import java.util.Optional;

/**
 * Une ligne de l'export, traduite dans le langage d'Illico et déjà validée :
 * une résidence, un de ses logements, et le titulaire du bail s'il n'est pas vacant.
 * C'est ce que la couche anticorruption livre au reste de l'application.
 */
public record LignePatrimoine(
    int numeroLigne,
    CodeExterne codeResidence,
    String nomResidence,
    Adresse adresse,
    CodeExterne codeLogement,
    Emplacement emplacement,
    TypeLogement type,
    Optional<Titulaire> titulaire) {

    /** Le titulaire du bail, tel que l'export le décrit. */
    public record Titulaire(CodeExterne code, Coordonnees coordonnees) {
    }
}
