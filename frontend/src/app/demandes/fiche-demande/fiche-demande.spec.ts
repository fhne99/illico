import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { of } from 'rxjs';
import { ActionDemande, DemandeVue, InterventionVue } from '../demandes.models';
import { FicheDemande } from './fiche-demande';

const NUMERO = '2027-000142';
const ADRESSE = `/api/demandes/${NUMERO}`;

function intervention(
  ordre: number,
  corpsDeMetier: InterventionVue['corpsDeMetier'],
  statut: InterventionVue['statut'],
): InterventionVue {
  return {
    ordre,
    corpsDeMetier,
    statut,
    creneauDebut: null,
    creneauFin: null,
    intervenantId: null,
  };
}

function demande(
  interventions: InterventionVue[],
  actionsPossibles: ActionDemande[],
  statutLibelle = 'Qualifiée',
): DemandeVue {
  return {
    numero: NUMERO,
    statut: 'QUALIFIEE',
    statutLibelle,
    canal: 'TELEPHONE',
    categorie: 'PLOMBERIE',
    urgence: 'URGENTE',
    echeance: '2027-02-04T08:00:00Z',
    saisieLe: '2027-02-01T08:00:00Z',
    description: 'Tache au plafond de la salle de bain',
    logementId: '3f1c2a6e-8b0d-4c4e-9f6a-2d7b1e5c9a10',
    residenceId: null,
    partieCommune: null,
    interventions,
    actionsPossibles,
  };
}

/** Le plafond : la fuite est réparée, le plaquiste est à planifier, le peintre attend son tour. */
const CHAINE_DU_PLAFOND = demande(
  [
    intervention(1, 'PLOMBIER', 'TERMINEE'),
    intervention(2, 'PLAQUISTE', 'A_PLANIFIER'),
    intervention(3, 'PEINTRE', 'A_PLANIFIER'),
  ],
  ['QUALIFIER', 'AJOUTER_INTERVENTION', 'PLANIFIER'],
);

describe('Fiche d’une demande', () => {
  let fixture: ComponentFixture<FicheDemande>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FicheDemande],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { paramMap: of(convertToParamMap({ numero: NUMERO })) },
        },
      ],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    connecter('GESTIONNAIRE');
    fixture = TestBed.createComponent(FicheDemande);
    fixture.detectChanges();
  });

  /** Le rôle du compte connecté décide de ce que la fiche propose (US-03). */
  function connecter(role: string): void {
    TestBed.inject(AuthService).chargerProfil().subscribe();
    http.expectOne('/api/auth/moi').flush({ identifiant: 'compte@logis-estuaire.fr', role });
  }

  afterEach(() => http.verify());

  const page = (): HTMLElement => fixture.nativeElement as HTMLElement;
  const boutons = (): string[] =>
    Array.from(page().querySelectorAll('button')).map((b) => b.textContent?.trim() ?? '');

  async function charger(vue: DemandeVue): Promise<void> {
    http.expectOne(ADRESSE).flush(vue);
    await fixture.whenStable();
    fixture.detectChanges();
  }

  function saisir(selecteur: string, valeur: string): void {
    const champ = page().querySelector<HTMLInputElement | HTMLSelectElement>(selecteur);
    if (!champ) {
      throw new Error(`Champ introuvable : ${selecteur}`);
    }
    champ.value = valeur;
    champ.dispatchEvent(new Event(champ instanceof HTMLSelectElement ? 'change' : 'input'));
  }

  function envoyer(selecteurFormulaire: string): void {
    page().querySelector(selecteurFormulaire)?.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('présente la chaîne des interventions dans l’ordre, en signalant l’intervention courante', async () => {
    await charger(CHAINE_DU_PLAFOND);

    const etapes = Array.from(page().querySelectorAll('ol.chaine li'));
    expect(etapes.map((e) => e.querySelector('.chaine__titre')?.textContent)).toEqual([
      'Plombier',
      'Plaquiste',
      'Peintre',
    ]);
    expect(etapes[1].getAttribute('aria-current')).toBe('step');
    expect(etapes[0].textContent).toContain('Terminée');
  });

  /** Critère d'US-22 : seule l'intervention courante peut être planifiée, pas la suivante. */
  it('ne propose de planifier que l’intervention courante', async () => {
    await charger(CHAINE_DU_PLAFOND);

    const titres = Array.from(page().querySelectorAll('h3')).map((h) => h.textContent?.trim());
    expect(titres).toContain('Planifier l’intervention 2 : Plaquiste');
    expect(titres.some((t) => t?.includes('Peintre'))).toBe(false);
  });

  /** Critère d'US-22 : la clôture n'est proposée que lorsque toutes les interventions sont terminées. */
  it('ne propose la clôture que si l’API la déclare possible', async () => {
    await charger(CHAINE_DU_PLAFOND);
    expect(boutons()).not.toContain('Clôturer la demande');

    fixture.destroy();
    fixture = TestBed.createComponent(FicheDemande);
    fixture.detectChanges();
    await charger(
      demande(
        [intervention(1, 'PLOMBIER', 'TERMINEE')],
        ['AJOUTER_INTERVENTION', 'CLOTURER'],
        'Terminée',
      ),
    );

    expect(boutons()).toContain('Clôturer la demande');
  });

  it('ajoute une intervention puis affiche la chaîne à jour et l’annonce', async () => {
    await charger(CHAINE_DU_PLAFOND);

    saisir('#nouvelle-intervention', 'ELECTRICIEN');
    envoyer('form:has(#nouvelle-intervention)');
    const requete = http.expectOne(`${ADRESSE}/interventions`);
    expect(requete.request.body).toEqual({ corpsDeMetier: 'ELECTRICIEN' });
    requete.flush({
      ...CHAINE_DU_PLAFOND,
      interventions: [
        ...CHAINE_DU_PLAFOND.interventions,
        intervention(4, 'ELECTRICIEN', 'A_PLANIFIER'),
      ],
    });
    await fixture.whenStable();
    fixture.detectChanges();

    expect(page().querySelectorAll('ol.chaine li')).toHaveLength(4);
    expect(page().querySelector('[role="status"]')?.textContent).toContain('Intervention ajoutée');
  });

  it('envoie le rendez-vous avec les heures saisies et l’intervenant choisi', async () => {
    await charger(CHAINE_DU_PLAFOND);

    saisir('#planification-date', '2027-02-08');
    saisir('#planification-debut', '09:00');
    saisir('#planification-fin', '11:00');
    saisir('#planification-intervenant', '7a9d4e21-3c5b-4f8a-b1e6-0d2c9f7a4b33');
    envoyer('form:has(#planification-date)');

    const requete = http.expectOne(`${ADRESSE}/planification`);
    expect(requete.request.body).toEqual({
      debut: new Date('2027-02-08T09:00:00').toISOString(),
      fin: new Date('2027-02-08T11:00:00').toISOString(),
      intervenantId: '7a9d4e21-3c5b-4f8a-b1e6-0d2c9f7a4b33',
    });
    requete.flush(CHAINE_DU_PLAFOND);
  });

  /** Si l'état a changé entre-temps, le refus du domaine est affiché et reçoit le focus. */
  it('affiche l’explication quand l’API refuse l’action', async () => {
    await charger(demande([intervention(1, 'PLOMBIER', 'TERMINEE')], ['CLOTURER'], 'Terminée'));

    page().querySelector<HTMLButtonElement>('.action__boutons button')?.click();
    http
      .expectOne(`${ADRESSE}/cloture`)
      .flush(
        { detail: 'Une demande au statut « Qualifiée » ne peut pas : être clôturée' },
        { status: 409, statusText: 'Conflict' },
      );
    await fixture.whenStable();
    fixture.detectChanges();

    const alerte = page().querySelector('[role="alert"]');
    expect(alerte?.textContent).toContain('ne peut pas : être clôturée');
    expect(document.activeElement).toBe(alerte);
  });

  /** US-03 : le responsable de résidence consulte la demande sans pouvoir agir dessus. */
  it('présente la demande en lecture seule au responsable de résidence', async () => {
    connecter('RESPONSABLE_RESIDENCE');
    await charger(CHAINE_DU_PLAFOND);

    expect(page().querySelector('.chaine')).not.toBeNull();
    expect(page().querySelectorAll('.fiche__actions form')).toHaveLength(0);
    expect(boutons()).toEqual([]);
    expect(page().textContent).toContain('Consultation seule');
  });

  it('indique clairement qu’une demande n’existe pas', async () => {
    http.expectOne(ADRESSE).flush(null, { status: 404, statusText: 'Not Found' });
    await fixture.whenStable();
    fixture.detectChanges();

    expect(page().querySelector('h1')?.textContent).toContain('Demande introuvable');
  });
});
