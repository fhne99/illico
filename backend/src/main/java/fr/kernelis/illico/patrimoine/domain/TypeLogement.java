package fr.kernelis.illico.patrimoine.domain;

import java.util.Arrays;
import java.util.Optional;

/** Typologie du logement, par nombre de pièces principales. */
public enum TypeLogement {
    T1, T2, T3, T4, T5, T6;

    /** Le type écrit dans l'export, sans tenir compte de la casse ni des espaces ; vide s'il est inconnu. */
    public static Optional<TypeLogement> depuisCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        String normalise = code.strip().toUpperCase();
        return Arrays.stream(values()).filter(type -> type.name().equals(normalise)).findFirst();
    }
}
