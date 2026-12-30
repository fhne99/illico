package fr.kernelis.illico.securite.application;

/** US-07 : un compte, et si son lien d'activation est bien parti. */
public record ResultatEnvoi(CompteVue compte, boolean lienEnvoye) {
}
