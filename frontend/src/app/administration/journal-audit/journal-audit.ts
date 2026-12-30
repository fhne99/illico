import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { libelleRole } from '../../core/auth/auth.models';
import { FiltresAudit, PageJournalAudit } from './journal-audit.models';
import { JournalAuditService } from './journal-audit.service';

const FORMAT_DATE = new Intl.DateTimeFormat('fr-FR', {
  dateStyle: 'short',
  timeStyle: 'medium',
  timeZone: 'Europe/Paris',
});

/**
 * US-04 : l'administrateur consulte le journal d'audit (qui a consulté ou modifié quelle demande
 * ou quel compte, et quand), filtré par période, auteur ou objet. Lecture seule : l'écran n'offre aucune modification,
 * et l'API n'en accepte aucune.
 */
@Component({
  selector: 'app-journal-audit',
  imports: [ReactiveFormsModule],
  templateUrl: './journal-audit.html',
  styleUrl: './journal-audit.scss',
})
export class JournalAudit {
  private readonly journal = inject(JournalAuditService);

  protected readonly filtres = new FormGroup({
    du: new FormControl('', { nonNullable: true }),
    au: new FormControl('', { nonNullable: true }),
    auteur: new FormControl('', { nonNullable: true }),
    objet: new FormControl('', { nonNullable: true }),
  });

  protected readonly resultat = signal<PageJournalAudit | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly erreurPeriode = signal(false);
  protected readonly chargement = signal(false);
  /** Les critères de la dernière recherche : la pagination les garde, même si le formulaire a changé depuis. */
  private criteres: FiltresAudit = {};

  protected readonly annonce = computed(() => {
    const page = this.resultat();
    if (this.chargement() || !page) {
      return '';
    }
    const nombre = page.nombreDEntrees;
    const entrees =
      nombre === 0 ? 'Aucune entrée' : nombre === 1 ? '1 entrée' : `${nombre} entrées`;
    return page.nombreDePages > 1
      ? `${entrees}, page ${page.page + 1} sur ${page.nombreDePages}.`
      : `${entrees}.`;
  });

  constructor() {
    this.charger(0);
  }

  protected rechercher(): void {
    const { du, au } = this.filtres.getRawValue();
    // Les dates ISO (aaaa-mm-jj) se comparent comme du texte
    this.erreurPeriode.set(du !== '' && au !== '' && du > au);
    if (this.erreurPeriode()) {
      return;
    }
    this.criteres = this.filtres.getRawValue();
    this.charger(0);
  }

  protected effacer(): void {
    this.filtres.reset();
    this.erreurPeriode.set(false);
    this.criteres = {};
    this.charger(0);
  }

  protected allerA(page: number): void {
    this.charger(page);
  }

  protected date(iso: string): string {
    return FORMAT_DATE.format(new Date(iso));
  }

  protected role(code: string | null): string {
    return code ? libelleRole(code) : 'Tâche automatique';
  }

  protected objet(type: string, reference: string): string {
    const libelles: Record<string, string> = {
      DEMANDE: 'Demande',
      COMPTE: 'Compte',
      LOCATAIRE: 'Locataire',
    };
    return `${libelles[type] ?? type} ${reference}`;
  }

  private charger(page: number): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.journal.rechercher(this.criteres, page).subscribe((reponse) => {
      this.chargement.set(false);
      if ('page' in reponse) {
        this.resultat.set(reponse.page);
      } else {
        this.erreur.set(reponse.erreur);
      }
    });
  }
}
