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
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { Observable } from 'rxjs';
import {
  ActionDemande,
  CATEGORIES,
  CORPS_DE_METIER,
  Categorie,
  CorpsDeMetier,
  DemandeVue,
  InterventionVue,
  STATUTS_INTERVENTION,
  URGENCES,
  Urgence,
  libelleDe,
} from '../demandes.models';
import { DemandesService, ResultatDemande } from '../demandes.service';

const FORMAT_IDENTIFIANT = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/**
 * Fiche d'une demande (US-22) : son état, la chaîne de ses interventions et les actions possibles.
 * Les boutons affichés sont exactement les actions que l'API déclare possibles : les règles du cycle
 * de vie (pattern State) restent dans le domaine, l'écran ne les recopie pas.
 */
@Component({
  selector: 'app-fiche-demande',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './fiche-demande.html',
  styleUrl: './fiche-demande.scss',
})
export class FicheDemande {
  private readonly demandes = inject(DemandesService);
  private readonly auth = inject(AuthService);
  private readonly injector = inject(Injector);

  protected readonly categories = CATEGORIES;
  protected readonly urgences = URGENCES;
  protected readonly corpsDeMetier = CORPS_DE_METIER;

  protected readonly demande = signal<DemandeVue | null>(null);
  protected readonly erreurChargement = signal<string | null>(null);
  /** Annonce polie du résultat d'une action, lue par les lecteurs d'écran sans interrompre. */
  protected readonly confirmation = signal('');
  protected readonly erreur = signal<string | null>(null);
  private readonly actionEnCours = signal(false);

  private readonly resumeErreur = viewChild<ElementRef<HTMLElement>>('resumeErreur');

  /** La première intervention non terminée : la seule que l'on peut planifier, démarrer ou terminer. */
  protected readonly interventionCourante = computed(
    () => this.demande()?.interventions.find((i) => i.statut !== 'TERMINEE') ?? null,
  );

  protected readonly qualification = new FormGroup({
    categorie: new FormControl<Categorie>('AUTRE', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    urgence: new FormControl<Urgence>('NORMALE', {
      nonNullable: true,
      validators: [Validators.required],
    }),
  });

  protected readonly ajout = new FormGroup({
    corpsDeMetier: new FormControl<CorpsDeMetier | ''>('', {
      nonNullable: true,
      validators: [Validators.required],
    }),
  });

  protected readonly planification = new FormGroup({
    date: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    heureDebut: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    heureFin: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    intervenantId: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(FORMAT_IDENTIFIANT)],
    }),
  });

  constructor() {
    inject(ActivatedRoute)
      .paramMap.pipe(takeUntilDestroyed())
      .subscribe((parametres) => this.charger(parametres.get('numero') ?? ''));
  }

  /**
   * US-03 : seul le gestionnaire agit sur une demande depuis cette fiche ; les autres rôles la consultent.
   * L'API applique la même règle : l'interface ne fait que ne pas proposer ce qui serait refusé.
   */
  protected readonly lectureSeule = computed(() => this.auth.profil()?.role !== 'GESTIONNAIRE');

  protected peut(action: ActionDemande): boolean {
    return !this.lectureSeule() && (this.demande()?.actionsPossibles.includes(action) ?? false);
  }

  protected libelleCorps(intervention: InterventionVue): string {
    return libelleDe(CORPS_DE_METIER, intervention.corpsDeMetier);
  }

  protected libelleStatut(intervention: InterventionVue): string {
    return STATUTS_INTERVENTION[intervention.statut];
  }

  protected libelleCategorie(demande: DemandeVue): string {
    return libelleDe(CATEGORIES, demande.categorie);
  }

  protected libelleUrgence(demande: DemandeVue): string {
    return libelleDe(URGENCES, demande.urgence);
  }

  /** Dates affichées à l'heure de Paris, lisibles telles quelles au téléphone. */
  protected dateLisible(iso: string): string {
    return new Date(iso).toLocaleString('fr-FR', {
      dateStyle: 'full',
      timeStyle: 'short',
      timeZone: 'Europe/Paris',
    });
  }

  protected qualifier(numero: string): void {
    const { categorie, urgence } = this.qualification.getRawValue();
    this.executer(this.demandes.qualifier(numero, categorie, urgence), 'Demande qualifiée.');
  }

  protected ajouterIntervention(numero: string): void {
    const corps = this.ajout.controls.corpsDeMetier.value;
    if (corps === '') {
      this.ajout.markAllAsTouched();
      this.signalerErreur('Choisissez le corps de métier de l’intervention à ajouter.');
      return;
    }
    this.executer(
      this.demandes.ajouterIntervention(numero, corps),
      'Intervention ajoutée à la chaîne.',
      () => this.ajout.reset(),
    );
  }

  protected planifier(numero: string): void {
    if (this.planification.invalid) {
      this.planification.markAllAsTouched();
      this.signalerErreur('Renseignez la date, les heures et l’identifiant de l’intervenant.');
      return;
    }
    const { date, heureDebut, heureFin, intervenantId } = this.planification.getRawValue();
    this.executer(
      this.demandes.planifier(numero, {
        // Heure saisie par le gestionnaire, dans le fuseau de son navigateur (Paris pour le bailleur)
        debut: new Date(`${date}T${heureDebut}:00`).toISOString(),
        fin: new Date(`${date}T${heureFin}:00`).toISOString(),
        intervenantId: intervenantId.trim(),
      }),
      'Rendez-vous enregistré.',
      () => this.planification.reset(),
    );
  }

  protected demarrer(numero: string): void {
    this.executer(this.demandes.demarrerIntervention(numero), 'Intervention démarrée.');
  }

  protected terminer(numero: string): void {
    this.executer(this.demandes.terminerIntervention(numero), 'Intervention terminée.');
  }

  protected signalerAbsence(numero: string): void {
    this.executer(
      this.demandes.signalerAbsence(numero),
      'Absence enregistrée : l’intervention est à replanifier.',
    );
  }

  protected cloturer(numero: string): void {
    this.executer(this.demandes.cloturer(numero), 'Demande close.');
  }

  private charger(numero: string): void {
    this.demandes.consulter(numero).subscribe((resultat) => {
      if ('demande' in resultat) {
        this.afficher(resultat.demande);
      } else {
        this.erreurChargement.set(resultat.erreur);
      }
    });
  }

  private executer(
    appel: Observable<ResultatDemande>,
    message: string,
    apresSucces?: () => void,
  ): void {
    if (this.actionEnCours()) {
      return;
    }
    this.actionEnCours.set(true);
    this.erreur.set(null);
    this.confirmation.set('');
    appel.subscribe((resultat) => {
      this.actionEnCours.set(false);
      if ('demande' in resultat) {
        this.afficher(resultat.demande);
        this.confirmation.set(message);
        apresSucces?.();
      } else {
        this.signalerErreur(resultat.erreur);
      }
    });
  }

  private afficher(demande: DemandeVue): void {
    this.demande.set(demande);
    this.qualification.setValue({ categorie: demande.categorie, urgence: demande.urgence });
  }

  private signalerErreur(message: string): void {
    this.erreur.set(message);
    afterNextRender(() => this.resumeErreur()?.nativeElement.focus(), { injector: this.injector });
  }
}
