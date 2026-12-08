package fr.kernelis.illico.securite.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Enregistre l'identifiant normalisé dans une simple colonne texte : le schéma de la base ne change pas. */
@Converter
public class IdentifiantNormaliseConverter implements AttributeConverter<IdentifiantNormalise, String> {

    @Override
    public String convertToDatabaseColumn(IdentifiantNormalise identifiant) {
        return identifiant == null ? null : identifiant.valeur();
    }

    @Override
    public IdentifiantNormalise convertToEntityAttribute(String valeur) {
        return valeur == null ? null : new IdentifiantNormalise(valeur);
    }
}
