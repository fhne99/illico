import {
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { RapportImport } from './imports.models';
import { ImportsService } from './imports.service';

const FORMAT_DATE = new Intl.DateTimeFormat('fr-FR', {
  dateStyle: 'long',
  timeStyle: 'short',
  timeZone: 'Europe/Paris',
});

/**
 * US-06 : l'administrateur suit les imports nocturnes du patrimoine, voit le détail des lignes écartées,
 * et peut lancer un import sans attendre la nuit (par exemple après un dépôt manuel du fichier).
 */
@Component({
  selector: 'app-imports',
  templateUrl: './imports.html',
  styleUrl: './imports.scss',
})
export class Imports {
  private readonly imports = inject(ImportsService);
  private readonly injector = inject(Injector);

  protected readonly rapports = signal<RapportImport[] | null>(null);
  protected readonly erreurChargement = signal<string | null>(null);
  protected readonly lancementEnCours = signal(false);
  /** Résultat du dernier lancement, annoncé poliment aux lecteurs d'écran. */
  protected readonly annonce = signal('');
  protected readonly erreurLancement = signal<string | null>(null);
  protected readonly rapportOuvert = signal<string | null>(null);

  protected readonly detail = computed(
    () => this.rapports()?.find((r) => r.id === this.rapportOuvert()) ?? null,
  );

  private readonly titreDetail = viewChild<ElementRef<HTMLElement>>('titreDetail');

  constructor() {
    this.imports.rapports().subscribe((resultat) => {
      if ('rapports' in resultat) {
        this.rapports.set(resultat.rapports);
      } else {
        this.erreurChargement.set(resultat.erreur);
      }
    });
  }

  protected lancer(): void {
    if (this.lancementEnCours()) {
      return;
    }
    this.lancementEnCours.set(true);
    this.erreurLancement.set(null);
    this.annonce.set('Import en cours…');
    this.imports.lancer().subscribe((resultat) => {
      this.lancementEnCours.set(false);
      if ('rapport' in resultat) {
        const rapport = resultat.rapport;
        this.rapports.update((liste) => [rapport, ...(liste ?? [])]);
        this.annonce.set(this.resume(rapport));
      } else {
        this.annonce.set('');
        this.erreurLancement.set(resultat.erreur);
      }
    });
  }

  /** Ouvre ou ferme le détail d'un rapport ; à l'ouverture, le focus va au titre du détail. */
  protected basculer(rapport: RapportImport): void {
    const ouvert = this.rapportOuvert() === rapport.id;
    this.rapportOuvert.set(ouvert ? null : rapport.id);
    if (!ouvert) {
      afterNextRender(() => this.titreDetail()?.nativeElement.focus(), { injector: this.injector });
    }
  }

  protected date(iso: string): string {
    return FORMAT_DATE.format(new Date(iso));
  }

  private resume(rapport: RapportImport): string {
    if (rapport.statut === 'REUSSI') {
      return `Import réussi : ${rapport.lignesCreees} lignes créées, ${rapport.lignesMisesAJour} mises à jour, ${rapport.lignesRejetees} rejetées.`;
    }
    return `Import ${rapport.statutLibelle.toLowerCase()} : ${rapport.motif ?? ''} Aucune donnée n’a été modifiée.`;
  }
}
