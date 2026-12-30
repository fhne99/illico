package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.securite.domain.Utilisateur;
import java.time.Instant;
import java.util.UUID;

/**
 * US-07 : un compte, tel que l'administrateur le voit. Rien de secret : ni empreinte du mot de passe,
 * ni secret du second facteur.
 */
public record CompteVue(
    UUID id,
    String identifiant,
    String role,
    String roleLibelle,
    String codeResidence,
    String statut,
    Instant derniereConnexion,
    Long joursSansConnexion,
    boolean aSignaler) {

    static CompteVue de(Utilisateur compte, Instant maintenant) {
        return new CompteVue(
            compte.getId(),
            compte.getIdentifiant().valeur(),
            compte.getRole().name(),
            compte.getRole().libelle(),
            compte.codeResidence().orElse(null),
            compte.getStatut().name(),
            compte.getDerniereConnexion(),
            compte.joursSansConnexion(maintenant).orElse(null),
            compte.estASignaler(maintenant));
    }
}
