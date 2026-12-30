import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { libelleRole } from '../core/auth/auth.models';
import { AuthService } from '../core/auth/auth.service';
import { PAGES_RESERVEES, aLeRole } from '../core/auth/autorisations';
import { UtilisateursService } from '../administration/utilisateurs/utilisateurs.service';

const FORMAT_NUMERO = /^\d{4}-\d{6}$/;

/**
 * Page d'arrivée après la connexion. Elle ne propose que les fonctions du rôle connecté (US-02) ;
 * les rôles encore sans écran voient un espace d'attente, enrichi par les prochaines user stories.
 */
@Component({
  selector: 'app-espace',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './espace.html',
  styleUrl: './espace.scss',
})
export class Espace {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly utilisateurs = inject(UtilisateursService);

  protected readonly role = computed(() => libelleRole(this.auth.profil()?.role ?? ''));
  protected readonly peutSaisir = computed(() =>
    aLeRole(this.auth.profil()?.role, PAGES_RESERVEES.saisieDemande),
  );
  protected readonly peutImporter = computed(() =>
    aLeRole(this.auth.profil()?.role, PAGES_RESERVEES.imports),
  );
  protected readonly peutGererPrestataires = computed(() =>
    aLeRole(this.auth.profil()?.role, PAGES_RESERVEES.prestataires),
  );
  protected readonly peutAuditer = computed(() =>
    aLeRole(this.auth.profil()?.role, PAGES_RESERVEES.journalAudit),
  );
  protected readonly peutGererComptes = computed(() =>
    aLeRole(this.auth.profil()?.role, PAGES_RESERVEES.utilisateurs),
  );
  protected readonly peutExercerLesDroits = computed(() =>
    aLeRole(this.auth.profil()?.role, PAGES_RESERVEES.locataires),
  );
  /** US-07 : comptes sans connexion depuis 90 jours, signalés dès l'arrivée de l'administrateur. */
  protected readonly comptesAVerifier = signal<number | null>(null);
  protected readonly estResponsable = computed(
    () => this.auth.profil()?.role === 'RESPONSABLE_RESIDENCE',
  );
  protected readonly peutConsulter = computed(() =>
    aLeRole(this.auth.profil()?.role, PAGES_RESERVEES.ficheDemande),
  );

  protected readonly recherche = new FormGroup({
    numero: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(FORMAT_NUMERO)],
    }),
  });
  protected readonly numeroInvalide = signal(false);

  constructor() {
    if (this.peutGererComptes()) {
      this.utilisateurs.lister().subscribe((resultat) => {
        if ('comptes' in resultat) {
          this.comptesAVerifier.set(resultat.comptes.filter((compte) => compte.aSignaler).length);
        }
      });
    }
  }

  protected ouvrirLaDemande(): void {
    const numero = this.recherche.controls.numero.value.trim();
    if (!FORMAT_NUMERO.test(numero)) {
      this.numeroInvalide.set(true);
      return;
    }
    this.numeroInvalide.set(false);
    void this.router.navigate(['/demandes', numero]);
  }
}
