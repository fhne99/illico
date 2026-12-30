import {
  Component,
  ElementRef,
  Injector,
  Signal,
  afterNextRender,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { FicheLocataire, Situation, nomComplet } from './locataires.models';
import { Fichier, LocatairesService } from './locataires.service';

/**
 * US-05 : l'administrateur répond aux demandes d'exercice de droits d'un locataire (RGPD).
 * Il le retrouve, exporte ses données dans un fichier lisible, ou les efface s'il a quitté son logement.
 * Chaque consultation, export et effacement est inscrit au journal d'audit.
 */
@Component({
  selector: 'app-locataires',
  imports: [ReactiveFormsModule],
  templateUrl: './locataires.html',
  styleUrl: './locataires.scss',
})
export class Locataires {
  private readonly locataires = inject(LocatairesService);
  private readonly injector = inject(Injector);

  protected readonly nomComplet = nomComplet;
  protected readonly recherche = new FormGroup({
    texte: new FormControl('', { nonNullable: true }),
  });
  protected readonly confirmation = new FormControl('', { nonNullable: true });

  protected readonly resultats = signal<FicheLocataire[] | null>(null);
  protected readonly erreurRecherche = signal<string | null>(null);
  protected readonly situation = signal<Situation | null>(null);
  protected readonly erreurFiche = signal<string | null>(null);
  protected readonly effacementOuvert = signal(false);
  protected readonly confirmationInvalide = signal(false);
  protected readonly envoiEnCours = signal(false);
  /** Résultat de la dernière opération, annoncé aux lecteurs d'écran. */
  protected readonly annonce = signal('');

  private readonly titreFiche = viewChild<ElementRef<HTMLElement>>('titreFiche');
  private readonly titreEffacement = viewChild<ElementRef<HTMLElement>>('titreEffacement');
  private readonly champRecherche = viewChild<ElementRef<HTMLElement>>('champRecherche');

  protected rechercher(): void {
    const texte = this.recherche.controls.texte.value.trim();
    this.situation.set(null);
    this.annonce.set('');
    if (texte.length < 2) {
      this.resultats.set(null);
      this.erreurRecherche.set('Saisissez au moins deux caractères du nom, du prénom ou du code.');
      return;
    }
    this.erreurRecherche.set(null);
    this.locataires.rechercher(texte).subscribe((resultat) => {
      if ('ok' in resultat) {
        this.resultats.set(resultat.ok);
      } else {
        this.erreurRecherche.set(resultat.erreur);
      }
    });
  }

  protected ouvrir(fiche: FicheLocataire): void {
    this.annonce.set('');
    this.erreurFiche.set(null);
    this.effacementOuvert.set(false);
    this.locataires.consulter(fiche.id).subscribe((resultat) => {
      if ('ok' in resultat) {
        this.situation.set(resultat.ok);
        this.focus(this.titreFiche);
      } else {
        this.erreurFiche.set(resultat.erreur);
      }
    });
  }

  protected exporter(situation: Situation): void {
    this.erreurFiche.set(null);
    this.locataires.exporter(situation.locataire.id).subscribe((resultat) => {
      if ('ok' in resultat) {
        telecharger(resultat.ok);
        this.annonce.set(
          `Export prêt : le fichier ${resultat.ok.nom} a été téléchargé. Remettez-le au locataire par un moyen sûr.`,
        );
      } else {
        this.erreurFiche.set(resultat.erreur);
      }
    });
  }

  protected ouvrirEffacement(): void {
    this.confirmation.reset();
    this.confirmationInvalide.set(false);
    this.erreurFiche.set(null);
    this.effacementOuvert.set(true);
    this.focus(this.titreEffacement);
  }

  protected annulerEffacement(): void {
    this.effacementOuvert.set(false);
  }

  protected effacer(situation: Situation): void {
    const saisie = this.confirmation.value.trim();
    this.confirmationInvalide.set(saisie.toUpperCase() !== situation.locataire.code.toUpperCase());
    if (this.confirmationInvalide() || this.envoiEnCours()) {
      return;
    }
    this.envoiEnCours.set(true);
    this.locataires.effacer(situation.locataire.id, saisie).subscribe((resultat) => {
      this.envoiEnCours.set(false);
      if ('ok' in resultat) {
        const effacement = resultat.ok;
        this.situation.set(null);
        this.effacementOuvert.set(false);
        this.resultats.update((liste) =>
          (liste ?? []).filter((fiche) => fiche.id !== situation.locataire.id),
        );
        this.annonce.set(
          `Données du locataire ${effacement.code} effacées : ` +
            `${effacement.demandesAnonymisees} demande(s) anonymisée(s)` +
            (effacement.compteSupprime ? ', compte Illico supprimé.' : '.'),
        );
        this.focus(this.champRecherche);
      } else {
        this.erreurFiche.set(resultat.erreur);
      }
    });
  }

  private focus(cible: Signal<ElementRef<HTMLElement> | undefined>): void {
    afterNextRender(() => cible()?.nativeElement.focus(), { injector: this.injector });
  }
}

/** Propose le fichier reçu au téléchargement, sans le garder en mémoire au-delà. */
function telecharger(fichier: Fichier): void {
  const adresse = URL.createObjectURL(fichier.contenu);
  const lien = document.createElement('a');
  lien.href = adresse;
  lien.download = fichier.nom;
  lien.click();
  URL.revokeObjectURL(adresse);
}
