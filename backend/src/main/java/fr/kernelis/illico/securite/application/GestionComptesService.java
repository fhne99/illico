package fr.kernelis.illico.securite.application;

import fr.kernelis.illico.prestataires.application.GestionIntervenantsService;
import fr.kernelis.illico.securite.domain.ActionAuditee;
import fr.kernelis.illico.securite.domain.EntreeAudit;
import fr.kernelis.illico.securite.domain.IdentifiantNormalise;
import fr.kernelis.illico.securite.domain.JetonActivation;
import fr.kernelis.illico.securite.domain.Role;
import fr.kernelis.illico.securite.domain.StatutCompte;
import fr.kernelis.illico.securite.domain.Totp;
import fr.kernelis.illico.securite.domain.Utilisateur;
import fr.kernelis.illico.securite.infrastructure.JetonActivationRepository;
import fr.kernelis.illico.securite.infrastructure.UtilisateurRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-07 : l'administrateur crée, modifie et désactive les comptes des agents et des techniciens.
 * Chaque opération est tracée dans le journal d'audit (US-04).
 */
@Service
@Transactional
public class GestionComptesService {

    private final UtilisateurRepository comptes;
    private final JetonActivationRepository jetons;
    private final EnvoiLienActivation envoi;
    private final GestionIntervenantsService intervenants;
    private final JournalAudit journal;
    private final Clock horloge;

    public GestionComptesService(UtilisateurRepository comptes, JetonActivationRepository jetons,
                                 EnvoiLienActivation envoi, GestionIntervenantsService intervenants,
                                 JournalAudit journal, Clock horloge) {
        this.comptes = comptes;
        this.jetons = jetons;
        this.envoi = envoi;
        this.intervenants = intervenants;
        this.journal = journal;
        this.horloge = horloge;
    }

    /** Les comptes à signaler d'abord (critère 3), puis par identifiant. */
    @Transactional(readOnly = true)
    public List<CompteVue> lister() {
        Instant maintenant = horloge.instant();
        return comptes.findAll().stream()
            .map(compte -> CompteVue.de(compte, maintenant))
            .sorted(Comparator.comparing(CompteVue::aSignaler).reversed().thenComparing(CompteVue::identifiant))
            .toList();
    }

    /** Critère 1 : le compte est créé en attente d'activation, et son titulaire reçoit un lien à usage unique. */
    public ResultatEnvoi creer(String identifiant, Role role, String codeResidence) {
        IdentifiantNormalise adresse = new IdentifiantNormalise(identifiant);
        if (comptes.existsByIdentifiant(adresse)) {
            throw new OperationSurCompteRefuseeException("Un compte existe déjà pour " + adresse.valeur());
        }
        verifierRole(role, adresse);
        Utilisateur compte = Utilisateur.creer(adresse.valeur(), role);
        if (role == Role.RESPONSABLE_RESIDENCE) {
            compte.modifier(role, codeResidence);
        }
        compte = comptes.save(compte);
        journal.tracer(ActionAuditee.CREATION_COMPTE, EntreeAudit.COMPTE, compte.getIdentifiant().valeur());
        return envoyerUnLien(compte);
    }

    public CompteVue modifier(UUID id, Role role, String codeResidence, UUID auteur) {
        Utilisateur compte = trouver(id);
        if (compte.getId().equals(auteur) && role != compte.getRole()) {
            throw new OperationSurCompteRefuseeException("Vous ne pouvez pas changer votre propre rôle.");
        }
        if (role != Role.ADMINISTRATEUR) {
            verifierQuIlResteUnAdministrateur(compte);
        }
        verifierRole(role, compte.getIdentifiant());
        compte.modifier(role, codeResidence);
        journal.tracer(ActionAuditee.MODIFICATION_COMPTE, EntreeAudit.COMPTE, compte.getIdentifiant().valeur());
        return CompteVue.de(comptes.save(compte), horloge.instant());
    }

    /** Critère 2 : le compte ne se connecte plus, et ses sessions ouvertes sont coupées (ControleDesSessions). */
    public CompteVue desactiver(UUID id, UUID auteur) {
        Utilisateur compte = trouver(id);
        if (compte.getId().equals(auteur)) {
            throw new OperationSurCompteRefuseeException("Vous ne pouvez pas désactiver votre propre compte.");
        }
        verifierQuIlResteUnAdministrateur(compte);
        Instant maintenant = horloge.instant();
        compte.desactiver();
        jetons.findByUtilisateurIdAndUtiliseLeIsNullAndAnnuleLeIsNull(compte.getId())
            .forEach(jeton -> jeton.annuler(maintenant));
        journal.tracer(ActionAuditee.DESACTIVATION_COMPTE, EntreeAudit.COMPTE, compte.getIdentifiant().valeur());
        return CompteVue.de(comptes.save(compte), maintenant);
    }

    /** Un lien perdu, expiré ou qui n'est pas parti : un nouveau lien annule les précédents. */
    public ResultatEnvoi renvoyerLien(UUID id) {
        Utilisateur compte = trouver(id);
        if (compte.getStatut() != StatutCompte.EN_ATTENTE_ACTIVATION) {
            throw new OperationSurCompteRefuseeException("Ce compte n'attend pas d'activation.");
        }
        return envoyerUnLien(compte);
    }

    private ResultatEnvoi envoyerUnLien(Utilisateur compte) {
        Instant maintenant = horloge.instant();
        jetons.findByUtilisateurIdAndUtiliseLeIsNullAndAnnuleLeIsNull(compte.getId())
            .forEach(ancien -> ancien.annuler(maintenant));
        String jeton = Jetons.nouveau();
        jetons.save(JetonActivation.emettre(compte.getId(), Jetons.empreinte(jeton), Totp.genererSecret(), maintenant));
        journal.tracer(ActionAuditee.ENVOI_LIEN_ACTIVATION, EntreeAudit.COMPTE, compte.getIdentifiant().valeur());
        boolean envoye = envoi.envoyer(compte.getIdentifiant().valeur(), compte.getRole(), jeton);
        return new ResultatEnvoi(CompteVue.de(compte, maintenant), envoye);
    }

    /**
     * Les locataires activent leur compte eux-mêmes, avec un code (US-09). Un technicien doit appartenir
     * à une entreprise sous contrat, sinon il ne verrait aucune demande (cloisonnement, US-03).
     */
    private void verifierRole(Role role, IdentifiantNormalise adresse) {
        if (role == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire");
        }
        if (role == Role.LOCATAIRE) {
            throw new IllegalArgumentException(
                "Les comptes des locataires ne se créent pas ici : chaque locataire active le sien avec son code.");
        }
        if (role == Role.TECHNICIEN && intervenants.intervenantDuTechnicien(adresse.valeur()).isEmpty()) {
            throw new IllegalArgumentException("Cette adresse n'est celle d'aucun technicien d'une entreprise "
                + "sous contrat : ajoutez d'abord le technicien dans Prestataires.");
        }
    }

    private void verifierQuIlResteUnAdministrateur(Utilisateur compte) {
        if (compte.getRole() == Role.ADMINISTRATEUR && compte.getStatut() == StatutCompte.ACTIF
            && comptes.countByRoleAndStatut(Role.ADMINISTRATEUR, StatutCompte.ACTIF) <= 1) {
            throw new OperationSurCompteRefuseeException(
                "C'est le dernier administrateur actif : Illico ne serait plus administrable.");
        }
    }

    private Utilisateur trouver(UUID id) {
        return comptes.findById(id).orElseThrow(CompteIntrouvableException::new);
    }
}
