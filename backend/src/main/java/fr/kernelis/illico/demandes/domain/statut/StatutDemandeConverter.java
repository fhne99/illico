package fr.kernelis.illico.demandes.domain.statut;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Enregistre le statut sous son code stable, dans une colonne texte. */
@Converter
public class StatutDemandeConverter implements AttributeConverter<StatutDemande, String> {

    @Override
    public String convertToDatabaseColumn(StatutDemande statut) {
        return statut == null ? null : statut.code();
    }

    @Override
    public StatutDemande convertToEntityAttribute(String code) {
        return code == null ? null : StatutDemande.depuisCode(code);
    }
}
