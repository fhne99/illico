import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { Intervenant } from '../prestataires.models';
import { PLATRERIE, REGIE } from '../prestataires-donnees.spec-helper';
import { FichePrestataire } from './fiche-prestataire';

describe('Fiche d’un intervenant (US-08)', () => {
  let fixture: ComponentFixture<FichePrestataire>;
  let http: HttpTestingController;

  async function ouvrir(intervenant: Intervenant): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [FichePrestataire],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: intervenant.id }) } },
        },
      ],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(FichePrestataire);
    fixture.detectChanges();
    http.expectOne(`/api/intervenants/${intervenant.id}`).flush(intervenant);
    await fixture.whenStable();
    fixture.detectChanges();
  }

  afterEach(() => http.verify());

  const page = (): HTMLElement => fixture.nativeElement as HTMLElement;

  function saisir(selecteur: string, valeur: string): void {
    const champ = page().querySelector<HTMLInputElement>(selecteur);
    if (!champ) {
      throw new Error(`Champ introuvable : ${selecteur}`);
    }
    champ.value = valeur;
    champ.dispatchEvent(new Event('input'));
  }

  const boutons = (): string[] =>
    Array.from(page().querySelectorAll('button')).map((b) => b.textContent?.trim() ?? '');

  it('préremplit le contrat avec les délais et les corps de métier', async () => {
    await ouvrir(PLATRERIE);

    expect(page().querySelector<HTMLInputElement>('#contrat-nom')?.value).toBe('Plâtrerie Morel');
    expect(page().querySelector<HTMLInputElement>('#contrat-urgente')?.value).toBe('48');
    expect(page().querySelector<HTMLInputElement>('#contrat-metier-PLAQUISTE')?.checked).toBe(true);
    expect(page().querySelector<HTMLInputElement>('#contrat-metier-PLOMBIER')?.checked).toBe(false);
  });

  it('rattache un technicien et annonce le résultat', async () => {
    await ouvrir(PLATRERIE);
    saisir('#technicien-nom', 'Morel');
    saisir('#technicien-prenom', 'Julien');
    saisir('#technicien-identifiant', 'julien.morel@platrerie-morel.fr');
    page().querySelector('form.fiche__ajout')?.dispatchEvent(new Event('submit'));

    const technicien = {
      id: 't9',
      nom: 'Morel',
      prenom: 'Julien',
      identifiant: 'julien.morel@platrerie-morel.fr',
    };
    http
      .expectOne('/api/intervenants/platrerie/techniciens')
      .flush({ ...PLATRERIE, techniciens: [technicien] });
    await fixture.whenStable();
    fixture.detectChanges();

    expect(page().querySelector('.fiche__techniciens')?.textContent).toContain('Julien Morel');
    expect(page().querySelector('[role="status"]')?.textContent).toContain('Technicien ajouté.');
  });

  it('demande une confirmation avant de mettre fin au contrat', async () => {
    await ouvrir(PLATRERIE);

    page().querySelector<HTMLButtonElement>('.fiche__fin button')?.click();
    fixture.detectChanges();
    http.expectNone('/api/intervenants/platrerie/desactivation');
    expect(boutons()).toContain('Confirmer la fin du contrat');

    Array.from(page().querySelectorAll<HTMLButtonElement>('.fiche__fin button'))
      .find((b) => b.textContent?.includes('Confirmer'))
      ?.click();
    http
      .expectOne('/api/intervenants/platrerie/desactivation')
      .flush({ ...PLATRERIE, actif: false });
    await fixture.whenStable();
    fixture.detectChanges();

    expect(page().textContent).toContain('Contrat terminé');
    expect(page().querySelector('#contrat-nom')).toBeNull();
    expect(page().querySelector('.fiche__fin')).toBeNull();
  });

  it('ne propose ni délais ni fin de contrat pour la régie', async () => {
    await ouvrir(REGIE);

    expect(page().querySelector('#contrat-immediate')).toBeNull();
    expect(page().querySelector('.fiche__fin')).toBeNull();
    expect(page().textContent).toContain('La régie suit les délais du bailleur');
  });

  it('annonce un technicien déjà rattaché ailleurs', async () => {
    await ouvrir(PLATRERIE);
    saisir('#technicien-nom', 'Benali');
    saisir('#technicien-identifiant', 'karim.benali@logis-estuaire.fr');
    page().querySelector('form.fiche__ajout')?.dispatchEvent(new Event('submit'));

    http
      .expectOne('/api/intervenants/platrerie/techniciens')
      .flush(
        { detail: 'Ce technicien est déjà rattaché à un intervenant' },
        { status: 409, statusText: 'Conflict' },
      );
    await fixture.whenStable();
    fixture.detectChanges();

    expect(page().querySelector('[role="alert"]')?.textContent).toContain('déjà rattaché');
  });
});
