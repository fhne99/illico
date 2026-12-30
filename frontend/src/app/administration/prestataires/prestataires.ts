import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { CORPS_DE_METIER, libelleDe } from '../../demandes/demandes.models';
import { FormulaireIntervenant } from './formulaire-intervenant/formulaire-intervenant';
import {
  Intervenant,
  LIBELLES_TYPE,
  SaisieIntervenant,
  delaisLisibles,
} from './prestataires.models';
import { PrestatairesService } from './prestataires.service';

/** US-08 : la régie et les entreprises prestataires, et l'ajout d'une entreprise sous contrat. */
@Component({
  selector: 'app-prestataires',
  imports: [RouterLink, FormulaireIntervenant],
  templateUrl: './prestataires.html',
  styleUrl: './prestataires.scss',
})
export class Prestataires {
  private readonly prestataires = inject(PrestatairesService);
  private readonly router = inject(Router);

  protected readonly intervenants = signal<Intervenant[] | null>(null);
  protected readonly erreurChargement = signal<string | null>(null);
  protected readonly ajoutOuvert = signal(false);
  protected readonly erreurAjout = signal<string | null>(null);
  protected readonly libellesType = LIBELLES_TYPE;
  protected readonly delais = delaisLisibles;

  constructor() {
    this.prestataires.lister().subscribe((resultat) => {
      if ('intervenants' in resultat) {
        this.intervenants.set(resultat.intervenants);
      } else {
        this.erreurChargement.set(resultat.erreur);
      }
    });
  }

  protected metiers(intervenant: Intervenant): string {
    return intervenant.corpsDeMetier.map((corps) => libelleDe(CORPS_DE_METIER, corps)).join(', ');
  }

  protected enregistrer(saisie: SaisieIntervenant): void {
    this.erreurAjout.set(null);
    this.prestataires.enregistrer(saisie).subscribe((resultat) => {
      if ('intervenant' in resultat) {
        void this.router.navigate(['/administration/prestataires', resultat.intervenant.id]);
      } else {
        this.erreurAjout.set(resultat.erreur);
      }
    });
  }
}
