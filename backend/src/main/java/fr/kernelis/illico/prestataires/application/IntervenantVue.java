package fr.kernelis.illico.prestataires.application;

import fr.kernelis.illico.prestataires.domain.Intervenant;
import java.util.List;
import java.util.UUID;

/** Un intervenant tel que l'API le présente à l'administrateur. */
public record IntervenantVue(
    UUID id,
    String nom,
    String type,
    boolean actif,
    List<String> corpsDeMetier,
    Delais delais,
    List<TechnicienVue> techniciens) {

    public record Delais(int heuresImmediate, int heuresUrgente, int joursNormale) {
    }

    public record TechnicienVue(UUID id, String nom, String prenom, String identifiant) {
    }

    static IntervenantVue de(Intervenant intervenant) {
        return new IntervenantVue(intervenant.getId(), intervenant.getNom(), intervenant.getType().name(),
            intervenant.isActif(),
            intervenant.getCorpsDeMetier().stream().map(Enum::name).sorted().toList(),
            intervenant.getDelais() == null ? null : new Delais(intervenant.getDelais().heuresImmediate(),
                intervenant.getDelais().heuresUrgente(), intervenant.getDelais().joursNormale()),
            intervenant.getTechniciens().stream()
                .map(t -> new TechnicienVue(t.getId(), t.getNom(), t.getPrenom(), t.getIdentifiant()))
                .toList());
    }
}
