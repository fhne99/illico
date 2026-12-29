package fr.kernelis.illico.patrimoine.domain.importation;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Rapport d'un import (critère de US-06) : lignes créées, mises à jour et rejetées, avec le motif de chaque rejet.
 * Il est enregistré quelle que soit l'issue, pour que l'administrateur voie aussi les imports refusés.
 */
@Entity
@Table(name = "rapport_import")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RapportImport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private Instant demarreLe;

    @Column(nullable = false, updatable = false)
    private Instant termineLe;

    @Column(length = 200, updatable = false)
    private String fichier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private StatutImport statut;

    @Column(nullable = false, updatable = false)
    private int lignesLues;

    @Column(nullable = false, updatable = false)
    private int lignesCreees;

    // Nom explicite : la règle de nommage ferait « lignes_misesajour » à cause de « AJour »
    @Column(name = "lignes_mises_a_jour", nullable = false, updatable = false)
    private int lignesMisesAJour;

    @Column(nullable = false, updatable = false)
    private int lignesRejetees;

    @Column(length = 300, updatable = false)
    private String motif;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "anomalie_import", joinColumns = @JoinColumn(name = "rapport_id"))
    @OrderBy("numeroLigne")
    private List<AnomalieImport> anomalies = new ArrayList<>();

    /** Une anomalie, telle qu'elle est conservée avec son rapport. */
    @Embeddable
    public record AnomalieImport(
        @Column(name = "numero_ligne", nullable = false) int numeroLigne,
        @Column(name = "motif", nullable = false, length = 300) String motif) {
    }

    private RapportImport(Instant demarreLe, Instant termineLe, String fichier, StatutImport statut, String motif) {
        this.demarreLe = demarreLe;
        this.termineLe = termineLe;
        this.fichier = fichier;
        this.statut = statut;
        this.motif = motif;
    }

    public static RapportImport reussi(Instant demarreLe, Instant termineLe, String fichier, ExportLu export,
                                       int creees, int misesAJour) {
        RapportImport rapport = new RapportImport(demarreLe, termineLe, fichier, StatutImport.REUSSI, null);
        rapport.compter(export);
        rapport.lignesCreees = creees;
        rapport.lignesMisesAJour = misesAJour;
        return rapport;
    }

    public static RapportImport refuse(Instant demarreLe, Instant termineLe, String fichier, ExportLu export,
                                       String motif) {
        RapportImport rapport = new RapportImport(demarreLe, termineLe, fichier, StatutImport.REFUSE, motif);
        rapport.compter(export);
        return rapport;
    }

    public static RapportImport echec(Instant demarreLe, Instant termineLe, String fichier, String motif) {
        return new RapportImport(demarreLe, termineLe, fichier, StatutImport.ECHEC, motif);
    }

    /** Un import refusé ou en échec n'a rien modifié : il faut prévenir l'exploitation. */
    public boolean demandeUneAlerte() {
        return statut != StatutImport.REUSSI;
    }

    private void compter(ExportLu export) {
        this.lignesLues = export.lignesLues();
        this.lignesRejetees = export.anomalies().size();
        export.anomalies().forEach(a -> anomalies.add(new AnomalieImport(a.numeroLigne(), a.motif())));
    }
}
