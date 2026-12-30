package fr.kernelis.illico.patrimoine.application;

import fr.kernelis.illico.patrimoine.domain.Locataire;
import fr.kernelis.illico.patrimoine.infrastructure.LocataireRepository;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-05 : les locataires, pour répondre à leurs demandes d'exercice de droits (accès, effacement).
 * Service publié du contexte Patrimoine : les droits des personnes s'appuient dessus sans ouvrir ses dépôts.
 */
@Service
@Transactional(readOnly = true)
public class RegistreLocataires {

    static final int RESULTATS_MAX = 20;

    private final LocataireRepository locataires;

    public RegistreLocataires(LocataireRepository locataires) {
        this.locataires = locataires;
    }

    /** Par nom, prénom ou code ; deux caractères au moins, pour ne pas lister tout le fichier. */
    public List<FicheLocataire> rechercher(String texte) {
        String saisi = texte == null ? "" : texte.strip().toLowerCase(Locale.ROOT);
        if (saisi.length() < 2) {
            throw new IllegalArgumentException("Saisissez au moins deux caractères du nom, du prénom ou du code");
        }
        String motif = "%" + saisi.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return locataires.rechercher(motif, PageRequest.of(0, RESULTATS_MAX)).stream()
            .map(FicheLocataire::de)
            .toList();
    }

    public FicheLocataire fiche(UUID id) {
        return FicheLocataire.de(trouver(id));
    }

    /** Vérifie que le locataire peut être effacé, sans rien effacer : l'appelant efface d'abord ce qui en dépend. */
    public FicheLocataire verifierEffacement(UUID id) {
        Locataire locataire = trouver(id);
        locataire.verifierQuIlPeutEtreEfface();
        return FicheLocataire.de(locataire);
    }

    /** US-05 : efface le locataire. Ses demandes, anonymisées, restent dans l'historique du logement. */
    @Transactional
    public void effacer(UUID id) {
        Locataire locataire = trouver(id);
        locataire.verifierQuIlPeutEtreEfface();
        locataires.delete(locataire);
    }

    private Locataire trouver(UUID id) {
        return locataires.findById(id).orElseThrow(LocataireIntrouvableException::new);
    }
}
