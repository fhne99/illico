package fr.kernelis.illico.rgpd.application;

import fr.kernelis.illico.demandes.application.DemandeVue;
import fr.kernelis.illico.patrimoine.application.FicheLocataire;
import fr.kernelis.illico.securite.application.CompteVue;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * US-05 : le fichier remis au locataire qui demande l'accès à ses données (article 15) ou leur portabilité
 * (article 20). Des noms de champs en français, des libellés plutôt que des codes, des dates à l'heure de Paris :
 * il se lit sans outil, et se réutilise.
 */
public record ExportDonneesLocataire(
    String document,
    String responsableDuTraitement,
    String finalite,
    String genereLe,
    Locataire locataire,
    CompteIllico compteIllico,
    List<Demande> demandes,
    String aSavoir) {

    public record Locataire(String code, String civilite, String nom, String prenom, String telephone,
                            String email, String situation, Logement logement) {
    }

    public record Logement(String code, String residence, String adresse, String batiment, String etage,
                           String porte) {
    }

    public record CompteIllico(String identifiant, String statut, String derniereConnexion) {
    }

    public record Demande(String numero, String saisieLe, String canal, String categorie, String urgence,
                          String statut, String description, String aResoudreAuPlusTardLe,
                          List<Intervention> interventions) {
    }

    public record Intervention(int ordre, String corpsDeMetier, String statut, String creneauDebut,
                               String creneauFin) {
    }

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy 'à' HH'h'mm", Locale.FRENCH)
        .withZone(ZoneId.of("Europe/Paris"));

    /** Les codes de l'application, en mots ; un code inconnu reste tel quel plutôt que de disparaître. */
    private static final Map<String, String> LIBELLES = Map.ofEntries(
        Map.entry("APPLICATION", "Application Illico"), Map.entry("TELEPHONE", "Téléphone"),
        Map.entry("AGENCE", "Agence"), Map.entry("RESPONSABLE_RESIDENCE", "Responsable de résidence"),
        Map.entry("PLOMBERIE", "Plomberie"), Map.entry("CHAUFFAGE", "Chauffage"),
        Map.entry("ELECTRICITE", "Électricité"), Map.entry("MENUISERIE", "Menuiserie"),
        Map.entry("SERRURERIE", "Serrurerie"), Map.entry("ASCENSEUR", "Ascenseur"),
        Map.entry("PARTIES_COMMUNES", "Parties communes"), Map.entry("NUISIBLES", "Nuisibles"),
        Map.entry("AUTRE", "Autre"), Map.entry("IMMEDIATE", "Immédiate"), Map.entry("URGENTE", "Urgente"),
        Map.entry("NORMALE", "Normale"), Map.entry("PLOMBIER", "Plombier"), Map.entry("CHAUFFAGISTE", "Chauffagiste"),
        Map.entry("ELECTRICIEN", "Électricien"), Map.entry("MENUISIER", "Menuisier"),
        Map.entry("SERRURIER", "Serrurier"), Map.entry("PLAQUISTE", "Plaquiste"), Map.entry("PEINTRE", "Peintre"),
        Map.entry("ASCENSORISTE", "Ascensoriste"), Map.entry("DESINSECTISEUR", "Désinsectiseur"),
        Map.entry("MULTI_SERVICES", "Multiservices"), Map.entry("A_PLANIFIER", "À planifier"),
        Map.entry("PLANIFIEE", "Planifiée"), Map.entry("EN_COURS", "En cours"), Map.entry("TERMINEE", "Terminée"),
        Map.entry("ACTIF", "Actif"), Map.entry("EN_ATTENTE_ACTIVATION", "En attente d'activation"),
        Map.entry("DESACTIVE", "Désactivé"));

    private static String libelle(String code) {
        return code == null ? null : LIBELLES.getOrDefault(code, code);
    }

    private static String date(Instant instant) {
        return instant == null ? null : DATE.format(instant);
    }

    static ExportDonneesLocataire de(FicheLocataire fiche, CompteVue compte, List<DemandeVue> demandes,
                                     Instant maintenant) {
        FicheLocataire.LogementDuLocataire lieu = fiche.logement();
        return new ExportDonneesLocataire(
            "Données personnelles vous concernant, détenues dans Illico",
            "Logis de l'Estuaire",
            "Traitement des demandes d'intervention dans votre logement (exécution du bail)",
            date(maintenant),
            new Locataire(fiche.code(), fiche.civilite(), fiche.nom(), fiche.prenom(), fiche.telephone(),
                fiche.email(), fiche.enPlace() ? "Titulaire du bail" : "Bail terminé",
                lieu == null ? null : new Logement(lieu.code(), lieu.residence(), lieu.adresse(), lieu.batiment(),
                    lieu.etage(), lieu.porte())),
            compte == null ? null : new CompteIllico(compte.identifiant(), libelle(compte.statut()),
                date(compte.derniereConnexion())),
            demandes.stream().map(ExportDonneesLocataire::demande).toList(),
            "Vos coordonnées viennent du logiciel de gestion locative de Logis de l'Estuaire. "
                + "Les accès à vos données sont tracés dans un journal conservé un an.");
    }

    private static Demande demande(DemandeVue vue) {
        return new Demande(vue.numero(), date(vue.saisieLe()), libelle(vue.canal()), libelle(vue.categorie()),
            libelle(vue.urgence()), vue.statutLibelle(), vue.description(), date(vue.echeance()),
            vue.interventions().stream()
                .map(i -> new Intervention(i.ordre(), libelle(i.corpsDeMetier()), libelle(i.statut()),
                    date(i.creneauDebut()), date(i.creneauFin())))
                .toList());
    }
}
