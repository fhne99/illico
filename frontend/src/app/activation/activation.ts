import {
  Component,
  ElementRef,
  Injector,
  Signal,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ActivationService, Invitation } from './activation.service';

type Etat = 'chargement' | 'formulaire' | 'perime' | 'indisponible' | 'active';

const LONGUEUR_MINIMALE = 12;

/**
 * US-07 : page publique d'activation d'un compte, ouverte depuis le lien reçu par mail.
 * Le jeton est lu après le « # » de l'adresse, puis effacé de la barre d'adresse et de l'historique.
 * Le titulaire choisit son mot de passe, ajoute la clé dans son application d'authentification,
 * et confirme avec un premier code : le compte n'est activé que si tout est correct.
 */
@Component({
  selector: 'app-activation',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './activation.html',
  styleUrl: './activation.scss',
})
export class Activation {
  private readonly activation = inject(ActivationService);
  private readonly injector = inject(Injector);
  private readonly jeton: string;

  protected readonly etat = signal<Etat>('chargement');
  protected readonly invitation = signal<Invitation | null>(null);
  protected readonly message = signal<string | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly envoye = signal(false);
  protected readonly envoiEnCours = signal(false);
  protected readonly motDePasseVisible = signal(false);
  protected readonly longueurMinimale = LONGUEUR_MINIMALE;

  /** La clé par groupes de 4 caractères : plus facile à recopier sans erreur. */
  protected readonly cleLisible = computed(
    () =>
      this.invitation()
        ?.cleSecondFacteur.match(/.{1,4}/g)
        ?.join(' ') ?? '',
  );

  protected readonly formulaire = new FormGroup({
    motDePasse: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(LONGUEUR_MINIMALE)],
    }),
    confirmation: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    code: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/^\d{6}$/)],
    }),
  });

  private readonly resumeErreur = viewChild<ElementRef<HTMLElement>>('resumeErreur');
  private readonly titreResultat = viewChild<ElementRef<HTMLElement>>('titreResultat');

  constructor() {
    this.jeton = decodeURIComponent(window.location.hash.replace(/^#/, ''));
    // Le jeton ne reste ni dans la barre d'adresse, ni dans l'historique du navigateur
    history.replaceState(history.state, '', window.location.pathname);
    if (!this.jeton) {
      this.etat.set('perime');
      this.message.set(
        'Ce lien d’activation est incomplet : ouvrez-le directement depuis le mail reçu.',
      );
      return;
    }
    this.activation.invitation(this.jeton).subscribe((resultat) => {
      if ('invitation' in resultat) {
        this.invitation.set(resultat.invitation);
        this.etat.set('formulaire');
      } else if ('perime' in resultat) {
        this.afficherResultat('perime', resultat.perime);
      } else {
        this.afficherResultat('indisponible', resultat.erreur);
      }
    });
  }

  protected invalide(nom: 'motDePasse' | 'confirmation' | 'code'): boolean {
    if (!this.envoye()) {
      return false;
    }
    if (nom === 'confirmation') {
      return this.confirmationDifferente();
    }
    return this.formulaire.controls[nom].invalid;
  }

  protected activer(): void {
    this.envoye.set(true);
    if (this.formulaire.invalid || this.confirmationDifferente() || this.envoiEnCours()) {
      return;
    }
    const { motDePasse, code } = this.formulaire.getRawValue();
    this.envoiEnCours.set(true);
    this.erreur.set(null);
    this.activation.activer(this.jeton, motDePasse, code).subscribe((resultat) => {
      this.envoiEnCours.set(false);
      if ('active' in resultat) {
        this.formulaire.reset();
        this.afficherResultat('active', null);
      } else if ('perime' in resultat) {
        this.formulaire.reset();
        this.afficherResultat('perime', resultat.perime);
      } else {
        this.formulaire.controls.code.reset();
        this.signaler('refuse' in resultat ? resultat.refuse : resultat.erreur);
      }
    });
  }

  private confirmationDifferente(): boolean {
    const { motDePasse, confirmation } = this.formulaire.getRawValue();
    return confirmation === '' || confirmation !== motDePasse;
  }

  private signaler(message: string): void {
    this.erreur.set(message);
    this.deplacerFocus(this.resumeErreur);
  }

  private afficherResultat(etat: Etat, message: string | null): void {
    this.message.set(message);
    this.etat.set(etat);
    this.deplacerFocus(this.titreResultat);
  }

  private deplacerFocus(cible: Signal<ElementRef<HTMLElement> | undefined>): void {
    afterNextRender(() => cible()?.nativeElement.focus(), { injector: this.injector });
  }
}
