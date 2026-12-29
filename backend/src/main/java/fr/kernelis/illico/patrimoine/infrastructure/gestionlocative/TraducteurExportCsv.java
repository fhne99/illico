package fr.kernelis.illico.patrimoine.infrastructure.gestionlocative;

import fr.kernelis.illico.patrimoine.domain.Adresse;
import fr.kernelis.illico.patrimoine.domain.CodeExterne;
import fr.kernelis.illico.patrimoine.domain.Coordonnees;
import fr.kernelis.illico.patrimoine.domain.Emplacement;
import fr.kernelis.illico.patrimoine.domain.TypeLogement;
import fr.kernelis.illico.patrimoine.domain.importation.Anomalie;
import fr.kernelis.illico.patrimoine.domain.importation.ExportIllisibleException;
import fr.kernelis.illico.patrimoine.domain.importation.ExportLu;
import fr.kernelis.illico.patrimoine.domain.importation.LignePatrimoine;
import fr.kernelis.illico.patrimoine.domain.importation.LignePatrimoine.Titulaire;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Couche anticorruption (DDD) entre le logiciel de gestion locative et le contexte Patrimoine.
 * Elle lit l'export CSV de l'éditeur, valide chaque ligne et la traduit dans le langage d'Illico.
 * Le format de l'éditeur ne se propage pas au-delà de cette classe : s'il change, seule elle change
 * (risque R2 du registre des risques). Le format est décrit dans docs/import-patrimoine.md.
 */
public class TraducteurExportCsv {

    static final char SEPARATEUR = ';';

    /** Colonnes attendues, dans un ordre quelconque. */
    static final List<String> COLONNES = List.of(
        "code_residence", "nom_residence", "adresse", "code_postal", "ville",
        "code_logement", "batiment", "etage", "porte", "type_logement",
        "code_locataire", "civilite", "nom", "prenom", "telephone", "email");

    private static final List<String> COLONNES_LOCATAIRE =
        List.of("code_locataire", "civilite", "nom", "prenom", "telephone", "email");

    public ExportLu traduire(String contenu) {
        List<String> lignes = contenu == null ? List.of() : contenu.lines().toList();
        if (lignes.isEmpty() || lignes.getFirst().isBlank()) {
            throw new ExportIllisibleException("L'export est vide : il ne contient même pas de ligne d'en-tête");
        }
        Map<String, Integer> positions = lireEnTete(lignes.getFirst());

        List<LignePatrimoine> valides = new ArrayList<>();
        List<Anomalie> anomalies = new ArrayList<>();
        Map<String, Integer> logementsVus = new HashMap<>();
        Map<String, Integer> locatairesVus = new HashMap<>();

        for (int i = 1; i < lignes.size(); i++) {
            String texte = lignes.get(i);
            if (texte.isBlank()) {
                continue;
            }
            int numero = i + 1; // numéro de ligne dans le fichier, en-tête compris
            try {
                LignePatrimoine ligne = traduireLigne(numero, champs(texte), positions);
                verifierUnicite(ligne, logementsVus, locatairesVus);
                valides.add(ligne);
            } catch (LigneRejetee rejet) {
                anomalies.add(new Anomalie(numero, rejet.getMessage()));
            }
        }
        return new ExportLu(valides, anomalies);
    }

    private static Map<String, Integer> lireEnTete(String enTete) {
        List<String> noms = champs(enTete.replace("\uFEFF", "")).stream()
            .map(nom -> nom.strip().toLowerCase(Locale.ROOT))
            .toList();
        Map<String, Integer> positions = new HashMap<>();
        for (int i = 0; i < noms.size(); i++) {
            positions.put(noms.get(i), i);
        }
        List<String> manquantes = COLONNES.stream().filter(colonne -> !positions.containsKey(colonne)).toList();
        if (!manquantes.isEmpty()) {
            throw new ExportIllisibleException(
                "L'en-tête de l'export ne correspond pas au format convenu ; colonnes absentes : "
                    + String.join(", ", manquantes));
        }
        return positions;
    }

    private static LignePatrimoine traduireLigne(int numero, List<String> champs, Map<String, Integer> positions) {
        if (champs.size() < positions.size()) {
            throw new LigneRejetee("Nombre de colonnes insuffisant");
        }
        Lecteur ligne = new Lecteur(champs, positions);

        CodeExterne codeResidence = code(ligne.valeur("code_residence"), "Code de résidence absent ou mal formé (colonne code_residence)");
        String nomResidence = ligne.valeur("nom_residence");
        if (nomResidence == null) {
            throw new LigneRejetee("Nom de résidence absent (colonne nom_residence)");
        }
        Adresse adresse;
        try {
            adresse = new Adresse(ligne.valeur("adresse"), ligne.valeur("code_postal"), ligne.valeur("ville"));
        } catch (IllegalArgumentException e) {
            throw new LigneRejetee("Adresse incomplète ou code postal mal formé (colonnes adresse, code_postal, ville)");
        }
        CodeExterne codeLogement = code(ligne.valeur("code_logement"), "Code de logement absent ou mal formé (colonne code_logement)");
        TypeLogement type = TypeLogement.depuisCode(ligne.valeur("type_logement"))
            .orElseThrow(() -> new LigneRejetee("Type de logement inconnu, T1 à T6 attendu (colonne type_logement)"));
        Emplacement emplacement = new Emplacement(ligne.valeur("batiment"), ligne.valeur("etage"), ligne.valeur("porte"));

        return new LignePatrimoine(numero, codeResidence, nomResidence, adresse, codeLogement, emplacement, type,
            titulaire(ligne));
    }

    /** Un logement vacant a toutes ses colonnes de locataire vides. */
    private static Optional<Titulaire> titulaire(Lecteur ligne) {
        if (COLONNES_LOCATAIRE.stream().allMatch(colonne -> ligne.valeur(colonne) == null)) {
            return Optional.empty();
        }
        CodeExterne code = code(ligne.valeur("code_locataire"), "Code du locataire absent ou mal formé (colonne code_locataire)");
        if (ligne.valeur("nom") == null) {
            throw new LigneRejetee("Nom du locataire absent (colonne nom)");
        }
        try {
            new Coordonnees(null, "contrôle", null, ligne.valeur("telephone"), null);
        } catch (IllegalArgumentException e) {
            throw new LigneRejetee("Téléphone mal formé, dix chiffres attendus (colonne telephone)");
        }
        try {
            return Optional.of(new Titulaire(code, new Coordonnees(ligne.valeur("civilite"), ligne.valeur("nom"),
                ligne.valeur("prenom"), ligne.valeur("telephone"), ligne.valeur("email"))));
        } catch (IllegalArgumentException e) {
            throw new LigneRejetee("Adresse électronique mal formée (colonne email)");
        }
    }

    /** Un logement n'a qu'une ligne, et un locataire n'est titulaire que d'un logement. */
    private static void verifierUnicite(LignePatrimoine ligne, Map<String, Integer> logementsVus,
                                        Map<String, Integer> locatairesVus) {
        Integer precedent = logementsVus.get(ligne.codeLogement().valeur());
        if (precedent != null) {
            throw new LigneRejetee("Logement déjà décrit à la ligne %d (colonne code_logement)".formatted(precedent));
        }
        if (ligne.titulaire().isPresent()) {
            String codeLocataire = ligne.titulaire().get().code().valeur();
            Integer autre = locatairesVus.get(codeLocataire);
            if (autre != null) {
                throw new LigneRejetee(
                    "Locataire déjà titulaire du logement de la ligne %d (colonne code_locataire)".formatted(autre));
            }
            locatairesVus.put(codeLocataire, ligne.numeroLigne());
        }
        logementsVus.put(ligne.codeLogement().valeur(), ligne.numeroLigne());
    }

    private static CodeExterne code(String valeur, String motif) {
        if (!CodeExterne.estValide(valeur)) {
            throw new LigneRejetee(motif);
        }
        return new CodeExterne(valeur);
    }

    /**
     * Découpe une ligne CSV : séparateur « ; », champs éventuellement entre guillemets,
     * un guillemet doublé (« "" ») valant un guillemet dans le texte.
     */
    static List<String> champs(String ligne) {
        List<String> champs = new ArrayList<>();
        StringBuilder courant = new StringBuilder();
        boolean entreGuillemets = false;
        for (int i = 0; i < ligne.length(); i++) {
            char c = ligne.charAt(i);
            if (entreGuillemets) {
                if (c == '"' && i + 1 < ligne.length() && ligne.charAt(i + 1) == '"') {
                    courant.append('"');
                    i++;
                } else if (c == '"') {
                    entreGuillemets = false;
                } else {
                    courant.append(c);
                }
            } else if (c == '"') {
                entreGuillemets = true;
            } else if (c == SEPARATEUR) {
                champs.add(courant.toString());
                courant.setLength(0);
            } else {
                courant.append(c);
            }
        }
        champs.add(courant.toString());
        return champs;
    }

    /** Accès aux champs d'une ligne par le nom de leur colonne ; un champ vide vaut null. */
    private record Lecteur(List<String> champs, Map<String, Integer> positions) {
        String valeur(String colonne) {
            String valeur = champs.get(positions.get(colonne)).strip();
            return valeur.isEmpty() ? null : valeur;
        }
    }

    /** Une ligne écartée, avec son motif ; ne sort pas de cette classe. */
    private static final class LigneRejetee extends RuntimeException {
        LigneRejetee(String motif) {
            super(motif, null, false, false);
        }
    }
}
