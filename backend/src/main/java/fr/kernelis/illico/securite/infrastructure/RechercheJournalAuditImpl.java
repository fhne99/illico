package fr.kernelis.illico.securite.infrastructure;

import fr.kernelis.illico.securite.domain.EntreeAudit;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

/**
 * Recherche à critères facultatifs, écrite avec l'API Criteria : chaque critère absent est simplement omis,
 * et les valeurs sont toujours passées en paramètres, jamais concaténées dans la requête.
 */
class RechercheJournalAuditImpl implements RechercheJournalAudit {

    private final EntityManager em;

    RechercheJournalAuditImpl(EntityManager em) {
        this.em = em;
    }

    @Override
    public Page<EntreeAudit> rechercher(Instant depuis, Instant jusqua, String auteur, String reference,
                                        Pageable page) {
        CriteriaBuilder cb = em.getCriteriaBuilder();

        CriteriaQuery<EntreeAudit> requete = cb.createQuery(EntreeAudit.class);
        Root<EntreeAudit> entree = requete.from(EntreeAudit.class);
        requete.where(criteres(cb, entree, depuis, jusqua, auteur, reference))
            // Les plus récentes d'abord ; l'identifiant départage deux entrées de la même date
            .orderBy(cb.desc(entree.get("survenueLe")), cb.asc(entree.get("id")));
        List<EntreeAudit> contenu = em.createQuery(requete)
            .setFirstResult((int) page.getOffset())
            .setMaxResults(page.getPageSize())
            .getResultList();

        CriteriaQuery<Long> comptage = cb.createQuery(Long.class);
        Root<EntreeAudit> comptees = comptage.from(EntreeAudit.class);
        comptage.select(cb.count(comptees)).where(criteres(cb, comptees, depuis, jusqua, auteur, reference));
        long total = em.createQuery(comptage).getSingleResult();

        return new PageImpl<>(contenu, page, total);
    }

    private static Predicate[] criteres(CriteriaBuilder cb, Root<EntreeAudit> entree, Instant depuis,
                                        Instant jusqua, String auteur, String reference) {
        List<Predicate> criteres = new ArrayList<>();
        if (depuis != null) {
            criteres.add(cb.greaterThanOrEqualTo(entree.get("survenueLe"), depuis));
        }
        if (jusqua != null) {
            criteres.add(cb.lessThan(entree.get("survenueLe"), jusqua));
        }
        if (auteur != null && !auteur.isBlank()) {
            String motif = "%" + echapper(auteur.trim().toLowerCase(Locale.ROOT)) + "%";
            criteres.add(cb.like(cb.lower(entree.get("auteurIdentifiant")), motif, '\\'));
        }
        if (reference != null && !reference.isBlank()) {
            criteres.add(cb.equal(entree.get("objetReference"), reference.trim()));
        }
        return criteres.toArray(Predicate[]::new);
    }

    /** Un « % » ou un « _ » saisi est cherché tel quel, et non comme un joker. */
    private static String echapper(String texte) {
        return texte.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
