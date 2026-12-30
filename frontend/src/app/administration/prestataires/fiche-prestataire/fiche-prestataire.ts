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
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { CORPS_DE_METIER, libelleDe } from '../../../demandes/demandes.models';
import { FormulaireIntervenant } from '../formulaire-intervenant/formulaire-intervenant';
import {
  Intervenant,
  LIBELLES_TYPE,
  SaisieIntervenant,
  delaisLisibles,
} from '../prestataires.models';
import { PrestatairesService, ResultatIntervenant } from '../prestataires.service';

/**
 * Fiche d'un intervenant (US-08) : son contrat, ses techniciens, et la fin du contrat, qui désactive
 * les comptes de ses techniciens. La désactivation demande une confirmation : elle n'est pas réversible.
 */
@Component({
  selector: 'app-fiche-prestataire',
  imports: [ReactiveFormsModule, RouterLink, FormulaireIntervenant],
  templateUrl: './fiche-prestataire.html',
  styleUrl: './fiche-prestataire.scss',
})
export class FichePrestataire {
  private readonly prestataires = inject(PrestatairesService);
  private readonly injector = inject(Injector);
  private readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';

  protected readonly intervenant = signal<Intervenant | null>(null);
  protected readonly erreurChargement = signal<string | null>(null);
  /** Annonce polie du résultat d'une action. */
  protected readonly confirmation = signal('');
  protected readonly erreur = signal<string | null>(null);
  protected readonly confirmationDesactivation = signal(false);
  /** Change à chaque enregistrement, pour recréer le formulaire du contrat avec les valeurs à jour. */
  protected readonly versionFormulaire = signal(0);

  protected readonly libellesType = LIBELLES_TYPE;
  protected readonly delais = delaisLisibles;

  protected readonly saisieActuelle = computed<SaisieIntervenant | null>(() => {
    const i = this.intervenant();
    return i ? { nom: i.nom, corpsDeMetier: i.corpsDeMetier, delais: i.delais } : null;
  });

  protected readonly ajoutTechnicien = new FormGroup({
    nom: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    prenom: new FormControl('', { nonNullable: true }),
    identifiant: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email],
    }),
  });

  private readonly resumeErreur = viewChild<ElementRef<HTMLElement>>('resumeErreur');
  private readonly boutonConfirmer = viewChild<ElementRef<HTMLElement>>('boutonConfirmer');

  constructor() {
    this.prestataires.consulter(this.id).subscribe((resultat) => {
      if ('intervenant' in resultat) {
        this.intervenant.set(resultat.intervenant);
      } else {
        this.erreurChargement.set(resultat.erreur);
      }
    });
  }

  protected metiers(intervenant: Intervenant): string {
    return intervenant.corpsDeMetier.map((corps) => libelleDe(CORPS_DE_METIER, corps)).join(', ');
  }

  protected champInvalide(nom: 'nom' | 'identifiant'): boolean {
    const champ = this.ajoutTechnicien.controls[nom];
    return champ.invalid && (champ.touched || champ.dirty);
  }

  protected modifier(saisie: SaisieIntervenant): void {
    this.agir(this.prestataires.modifier(this.id, saisie), 'Contrat enregistré.');
  }

  protected ajouterTechnicien(): void {
    if (this.ajoutTechnicien.invalid) {
      this.ajoutTechnicien.markAllAsTouched();
      return;
    }
    const technicien = this.ajoutTechnicien.getRawValue();
    this.agir(this.prestataires.ajouterTechnicien(this.id, technicien), 'Technicien ajouté.', () =>
      this.ajoutTechnicien.reset(),
    );
  }

  protected demanderDesactivation(): void {
    this.confirmationDesactivation.set(true);
    afterNextRender(() => this.boutonConfirmer()?.nativeElement.focus(), {
      injector: this.injector,
    });
  }

  protected desactiver(): void {
    this.confirmationDesactivation.set(false);
    this.agir(
      this.prestataires.desactiver(this.id),
      'Contrat terminé : l’entreprise et les comptes de ses techniciens sont désactivés.',
    );
  }

  private agir(action: Observable<ResultatIntervenant>, message: string, apres?: () => void): void {
    this.erreur.set(null);
    this.confirmation.set('');
    action.subscribe((resultat) => {
      if ('intervenant' in resultat) {
        this.intervenant.set(resultat.intervenant);
        this.versionFormulaire.update((v) => v + 1);
        this.confirmation.set(message);
        apres?.();
      } else {
        this.erreur.set(resultat.erreur);
        afterNextRender(() => this.resumeErreur()?.nativeElement.focus(), {
          injector: this.injector,
        });
      }
    });
  }
}
