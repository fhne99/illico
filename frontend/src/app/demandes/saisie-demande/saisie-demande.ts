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
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  CANAUX,
  CATEGORIES,
  Canal,
  Categorie,
  DemandeVue,
  SaisieDemande as Saisie,
  URGENCES,
  Urgence,
} from '../demandes.models';
import { DemandesService } from '../demandes.service';

type Lieu = 'logement' | 'partie-commune';

const FORMAT_IDENTIFIANT = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const AU_MOINS_UN_CARACTERE = /\S/;

/**
 * US-11 : un gestionnaire saisit une demande pour le compte d'un locataire qui a appelé ou s'est présenté.
 * Le logement est désigné par son identifiant en attendant la recherche par adresse (référentiel du patrimoine).
 * Accessibilité : questions à choix dans des fieldset avec légende, erreurs reliées à leur champ,
 * résumé d'erreur annoncé, focus déplacé sur la confirmation.
 */
@Component({
  selector: 'app-saisie-demande',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './saisie-demande.html',
  styleUrl: './saisie-demande.scss',
})
export class SaisieDemande {
  private readonly demandes = inject(DemandesService);
  private readonly injector = inject(Injector);

  protected readonly canaux = CANAUX;
  protected readonly categories = CATEGORIES;
  protected readonly urgences = URGENCES;

  protected readonly erreur = signal<string | null>(null);
  protected readonly demandeCreee = signal<DemandeVue | null>(null);
  private readonly envoiEnCours = signal(false);

  private readonly resumeErreur = viewChild<ElementRef<HTMLElement>>('resumeErreur');
  private readonly titreConfirmation = viewChild<ElementRef<HTMLElement>>('titreConfirmation');
  private readonly titrePage = viewChild<ElementRef<HTMLElement>>('titrePage');

  protected readonly formulaire = new FormGroup({
    canal: new FormControl<Canal>('TELEPHONE', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    lieu: new FormControl<Lieu>('logement', { nonNullable: true }),
    logementId: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(FORMAT_IDENTIFIANT)],
    }),
    residenceId: new FormControl(
      { value: '', disabled: true },
      {
        nonNullable: true,
        validators: [Validators.required, Validators.pattern(FORMAT_IDENTIFIANT)],
      },
    ),
    partieCommune: new FormControl(
      { value: '', disabled: true },
      {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.pattern(AU_MOINS_UN_CARACTERE),
          Validators.maxLength(120),
        ],
      },
    ),
    description: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.pattern(AU_MOINS_UN_CARACTERE),
        Validators.maxLength(2000),
      ],
    }),
    categorie: new FormControl<Categorie | ''>('', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    urgence: new FormControl<Urgence>('NORMALE', {
      nonNullable: true,
      validators: [Validators.required],
    }),
  });

  constructor() {
    // Seuls les champs du lieu choisi sont actifs : les autres ne sont ni validés ni envoyés
    this.formulaire.controls.lieu.valueChanges.pipe(takeUntilDestroyed()).subscribe((lieu) => {
      const { logementId, residenceId, partieCommune } = this.formulaire.controls;
      if (lieu === 'logement') {
        logementId.enable();
        residenceId.disable();
        partieCommune.disable();
      } else {
        logementId.disable();
        residenceId.enable();
        partieCommune.enable();
      }
    });
  }

  protected get dansUnLogement(): boolean {
    return this.formulaire.controls.lieu.value === 'logement';
  }

  protected champInvalide(controle: AbstractControl): boolean {
    return controle.enabled && controle.invalid && (controle.touched || controle.dirty);
  }

  protected envoyer(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      this.signalerErreur('Le formulaire contient des erreurs : corrigez les champs signalés.');
      return;
    }
    if (this.envoiEnCours()) {
      return;
    }
    this.envoiEnCours.set(true);
    this.erreur.set(null);
    this.demandes.saisirPourLeCompte(this.saisie()).subscribe((resultat) => {
      this.envoiEnCours.set(false);
      if ('demande' in resultat) {
        this.demandeCreee.set(resultat.demande);
        this.deplacerFocus(this.titreConfirmation);
      } else {
        this.signalerErreur(resultat.erreur);
      }
    });
  }

  /** Après une saisie, le gestionnaire enchaîne souvent avec l'appel suivant. */
  protected saisirUneAutreDemande(): void {
    this.formulaire.reset();
    this.demandeCreee.set(null);
    this.erreur.set(null);
    this.deplacerFocus(this.titrePage);
  }

  /** L'échéance est affichée à l'heure de Paris, en toutes lettres, pour être lue au locataire. */
  protected echeanceLisible(demande: DemandeVue): string {
    return new Date(demande.echeance).toLocaleString('fr-FR', {
      dateStyle: 'full',
      timeStyle: 'short',
      timeZone: 'Europe/Paris',
    });
  }

  private saisie(): Saisie {
    const valeurs = this.formulaire.getRawValue();
    const lieu =
      valeurs.lieu === 'logement'
        ? { logementId: valeurs.logementId.trim() }
        : { residenceId: valeurs.residenceId.trim(), partieCommune: valeurs.partieCommune.trim() };
    return {
      canal: valeurs.canal,
      ...lieu,
      description: valeurs.description.trim(),
      categorie: valeurs.categorie as Categorie,
      urgence: valeurs.urgence,
    };
  }

  private signalerErreur(message: string): void {
    this.erreur.set(message);
    this.deplacerFocus(this.resumeErreur);
  }

  private deplacerFocus(cible: Signal<ElementRef<HTMLElement> | undefined>): void {
    afterNextRender(() => cible()?.nativeElement.focus(), { injector: this.injector });
  }
}
