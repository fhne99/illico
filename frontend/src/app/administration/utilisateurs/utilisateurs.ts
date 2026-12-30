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
import { NgTemplateOutlet } from '@angular/common';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth/auth.service';
import { Compte, LIBELLES_STATUT, ROLES_ATTRIBUABLES, ResultatEnvoi } from './utilisateurs.models';
import { UtilisateursService } from './utilisateurs.service';

const FORMAT_DATE = new Intl.DateTimeFormat('fr-FR', {
  dateStyle: 'medium',
  timeZone: 'Europe/Paris',
});

/** Ce que montre le panneau sous l'en-tête : rien, la création, la modification ou la désactivation d'un compte. */
type Panneau =
  | { mode: 'aucun' }
  | { mode: 'creation' }
  | { mode: 'modification'; compte: Compte }
  | { mode: 'desactivation'; compte: Compte };

/**
 * US-07 : l'administrateur gère les comptes des agents et des techniciens. Il les crée (un lien d'activation
 * part au titulaire), change leur rôle, les désactive, et voit ceux qui ne servent plus depuis 90 jours.
 */
@Component({
  selector: 'app-utilisateurs',
  imports: [ReactiveFormsModule, NgTemplateOutlet],
  templateUrl: './utilisateurs.html',
  styleUrl: './utilisateurs.scss',
})
export class Utilisateurs {
  private readonly utilisateurs = inject(UtilisateursService);
  private readonly auth = inject(AuthService);
  private readonly injector = inject(Injector);

  protected readonly roles = ROLES_ATTRIBUABLES;
  protected readonly libellesStatut = LIBELLES_STATUT;

  protected readonly comptes = signal<Compte[] | null>(null);
  protected readonly erreurChargement = signal<string | null>(null);
  protected readonly panneau = signal<Panneau>({ mode: 'aucun' });
  protected readonly erreurPanneau = signal<string | null>(null);
  protected readonly envoiEnCours = signal(false);
  /** Résultat de la dernière opération, annoncé aux lecteurs d'écran. */
  protected readonly annonce = signal('');
  protected readonly seulementASignaler = signal(false);
  protected readonly formulaireEnvoye = signal(false);

  protected readonly aSignaler = computed(() => (this.comptes() ?? []).filter((c) => c.aSignaler));
  protected readonly affiches = computed(() =>
    this.seulementASignaler() ? this.aSignaler() : (this.comptes() ?? []),
  );

  protected readonly formulaire = new FormGroup({
    identifiant: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email],
    }),
    role: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    codeResidence: new FormControl('', { nonNullable: true }),
  });

  private readonly titrePanneau = viewChild<ElementRef<HTMLElement>>('titrePanneau');

  constructor() {
    this.charger();
  }

  protected estMoi(compte: Compte): boolean {
    return compte.identifiant === this.auth.profil()?.identifiant;
  }

  protected roleChoisi(): string {
    return this.formulaire.controls.role.value;
  }

  protected champInvalide(nom: 'identifiant' | 'role' | 'codeResidence'): boolean {
    const champ = this.formulaire.controls[nom];
    return (
      this.formulaireEnvoye() &&
      (champ.invalid || (nom === 'codeResidence' && this.residenceManquante()))
    );
  }

  protected ouvrirCreation(): void {
    this.formulaire.reset();
    this.ouvrir({ mode: 'creation' });
  }

  protected ouvrirModification(compte: Compte): void {
    this.formulaire.reset({
      identifiant: compte.identifiant,
      role: compte.role,
      codeResidence: compte.codeResidence ?? '',
    });
    this.ouvrir({ mode: 'modification', compte });
  }

  protected ouvrirDesactivation(compte: Compte): void {
    this.ouvrir({ mode: 'desactivation', compte });
  }

  protected fermer(): void {
    this.panneau.set({ mode: 'aucun' });
    this.erreurPanneau.set(null);
  }

  protected enregistrer(): void {
    const panneau = this.panneau();
    this.formulaireEnvoye.set(true);
    const identifiantAVerifier = panneau.mode === 'creation';
    if (
      (identifiantAVerifier && this.formulaire.controls.identifiant.invalid) ||
      this.formulaire.controls.role.invalid ||
      this.residenceManquante() ||
      this.envoiEnCours()
    ) {
      return;
    }
    const { identifiant, role, codeResidence } = this.formulaire.getRawValue();
    const residence = role === 'RESPONSABLE_RESIDENCE' ? codeResidence.trim() : null;
    this.envoiEnCours.set(true);
    this.erreurPanneau.set(null);
    if (panneau.mode === 'creation') {
      this.utilisateurs.creer(identifiant.trim(), role, residence).subscribe((resultat) => {
        this.envoiEnCours.set(false);
        if ('envoi' in resultat) {
          this.remplacer(resultat.envoi.compte);
          this.terminer(this.messageEnvoi(resultat.envoi, 'Compte créé'));
        } else {
          this.erreurPanneau.set(resultat.erreur);
        }
      });
    } else if (panneau.mode === 'modification') {
      this.utilisateurs.modifier(panneau.compte.id, role, residence).subscribe((resultat) => {
        this.envoiEnCours.set(false);
        if ('compte' in resultat) {
          this.remplacer(resultat.compte);
          this.terminer(`Compte de ${resultat.compte.identifiant} modifié.`);
        } else {
          this.erreurPanneau.set(resultat.erreur);
        }
      });
    }
  }

  protected confirmerDesactivation(compte: Compte): void {
    if (this.envoiEnCours()) {
      return;
    }
    this.envoiEnCours.set(true);
    this.erreurPanneau.set(null);
    this.utilisateurs.desactiver(compte.id).subscribe((resultat) => {
      this.envoiEnCours.set(false);
      if ('compte' in resultat) {
        this.remplacer(resultat.compte);
        this.terminer(
          `Compte de ${resultat.compte.identifiant} désactivé : il ne peut plus se connecter.`,
        );
      } else {
        this.erreurPanneau.set(resultat.erreur);
      }
    });
  }

  protected renvoyerLien(compte: Compte): void {
    this.annonce.set('');
    this.utilisateurs.renvoyerLien(compte.id).subscribe((resultat) => {
      if ('envoi' in resultat) {
        this.remplacer(resultat.envoi.compte);
        this.annonce.set(this.messageEnvoi(resultat.envoi, 'Nouveau lien'));
      } else {
        this.annonce.set(resultat.erreur);
      }
    });
  }

  protected derniereConnexion(compte: Compte): string {
    if (compte.derniereConnexion) {
      return FORMAT_DATE.format(new Date(compte.derniereConnexion));
    }
    return compte.statut === 'ACTIF' ? 'Jamais connecté' : '—';
  }

  private residenceManquante(): boolean {
    return (
      this.formulaire.controls.role.value === 'RESPONSABLE_RESIDENCE' &&
      this.formulaire.controls.codeResidence.value.trim() === ''
    );
  }

  private messageEnvoi(envoi: ResultatEnvoi, debut: string): string {
    return envoi.lienEnvoye
      ? `${debut} : un lien d’activation, valable 7 jours, a été envoyé à ${envoi.compte.identifiant}.`
      : `${debut}, mais le mail n’a pas pu partir : utilisez « Renvoyer le lien » dans quelques instants.`;
  }

  private ouvrir(panneau: Panneau): void {
    this.erreurPanneau.set(null);
    this.formulaireEnvoye.set(false);
    this.annonce.set('');
    this.panneau.set(panneau);
    afterNextRender(() => this.titrePanneau()?.nativeElement.focus(), { injector: this.injector });
  }

  private terminer(message: string): void {
    this.panneau.set({ mode: 'aucun' });
    this.annonce.set(message);
  }

  private remplacer(compte: Compte): void {
    this.comptes.update((liste) => {
      const actuelle = liste ?? [];
      return actuelle.some((c) => c.id === compte.id)
        ? actuelle.map((c) => (c.id === compte.id ? compte : c))
        : [...actuelle, compte];
    });
  }

  private charger(): void {
    this.utilisateurs.lister().subscribe((resultat) => {
      if ('comptes' in resultat) {
        this.comptes.set(resultat.comptes);
      } else {
        this.erreurChargement.set(resultat.erreur);
      }
    });
  }
}
