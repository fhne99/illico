package fr.kernelis.illico.demandes.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Enregistre le numéro sous sa forme lisible (« 2027-000142 ») : c'est aussi celle que l'on recherche. */
@Converter
public class NumeroDemandeConverter implements AttributeConverter<NumeroDemande, String> {

    @Override
    public String convertToDatabaseColumn(NumeroDemande numero) {
        return numero == null ? null : numero.libelle();
    }

    @Override
    public NumeroDemande convertToEntityAttribute(String libelle) {
        return libelle == null ? null : NumeroDemande.depuisLibelle(libelle);
    }
}
