import { Component, OnInit, input, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { CORPS_DE_METIER, CorpsDeMetier } from '../../../demandes/demandes.models';
import { SaisieIntervenant } from '../prestataires.models';

/**
 * Formulaire d'une entreprise : nom, corps de métier et délais contractuels. Partagé par l'ajout
 * d'une entreprise et la modification de son contrat ; la régie n'a pas de délais contractuels.
 * Les règles fines (délais ordonnés, nom unique) restent dans l'API, qui explique un refus.
 */
@Component({
  selector: 'app-formulaire-intervenant',
  imports: [ReactiveFormsModule],
  templateUrl: './formulaire-intervenant.html',
  styleUrl: './formulaire-intervenant.scss',
})
export class FormulaireIntervenant implements OnInit {
  readonly initial = input<SaisieIntervenant | null>(null);
  readonly avecDelais = input(true);
  readonly libelleBouton = input('Enregistrer');
  /** Préfixe des identifiants HTML : deux formulaires peuvent cohabiter sur une page. */
  readonly prefixe = input('intervenant');
  readonly envoye = output<SaisieIntervenant>();

  protected readonly metiers = CORPS_DE_METIER;
  protected readonly choisis = signal<ReadonlySet<CorpsDeMetier>>(new Set());
  protected readonly erreurCorps = signal(false);

  protected readonly formulaire = new FormGroup({
    nom: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(120)],
    }),
    heuresImmediate: new FormControl<number | null>(null, [Validators.required, Validators.min(1)]),
    heuresUrgente: new FormControl<number | null>(null, [Validators.required, Validators.min(1)]),
    joursNormale: new FormControl<number | null>(null, [Validators.required, Validators.min(1)]),
  });

  ngOnInit(): void {
    const initial = this.initial();
    if (initial) {
      this.formulaire.patchValue({
        nom: initial.nom,
        heuresImmediate: initial.delais?.heuresImmediate ?? null,
        heuresUrgente: initial.delais?.heuresUrgente ?? null,
        joursNormale: initial.delais?.joursNormale ?? null,
      });
      this.choisis.set(new Set(initial.corpsDeMetier));
    }
    if (!this.avecDelais()) {
      for (const champ of ['heuresImmediate', 'heuresUrgente', 'joursNormale'] as const) {
        this.formulaire.controls[champ].disable();
      }
    }
  }

  protected basculer(metier: CorpsDeMetier, coche: boolean): void {
    const suivant = new Set(this.choisis());
    if (coche) {
      suivant.add(metier);
    } else {
      suivant.delete(metier);
    }
    this.choisis.set(suivant);
    this.erreurCorps.set(false);
  }

  protected invalide(champ: keyof typeof this.formulaire.controls): boolean {
    const controle = this.formulaire.controls[champ];
    return controle.invalid && (controle.touched || controle.dirty);
  }

  protected envoyer(): void {
    const sansCorps = this.choisis().size === 0;
    this.erreurCorps.set(sansCorps);
    if (this.formulaire.invalid || sansCorps) {
      this.formulaire.markAllAsTouched();
      return;
    }
    const valeur = this.formulaire.getRawValue();
    this.envoye.emit({
      nom: valeur.nom.trim(),
      corpsDeMetier: this.metiers.map((m) => m.valeur).filter((m) => this.choisis().has(m)),
      delais: this.avecDelais()
        ? {
            heuresImmediate: Number(valeur.heuresImmediate),
            heuresUrgente: Number(valeur.heuresUrgente),
            joursNormale: Number(valeur.joursNormale),
          }
        : null,
    });
  }
}
