import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { PLATRERIE, REGIE } from './prestataires-donnees.spec-helper';
import { Prestataires } from './prestataires';

describe('Régie et prestataires (US-08)', () => {
  let fixture: ComponentFixture<Prestataires>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Prestataires],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Prestataires);
    fixture.detectChanges();
    http.expectOne('/api/intervenants').flush([REGIE, PLATRERIE]);
    await fixture.whenStable();
    fixture.detectChanges();
  });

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

  it('présente la régie puis les prestataires, avec leurs métiers, délais et techniciens', () => {
    const lignes = page().querySelectorAll('tbody tr');
    expect(lignes).toHaveLength(2);
    expect(lignes[0].textContent).toContain('Régie');
    expect(lignes[0].textContent).toContain('Délais du bailleur');
    expect(lignes[1].textContent).toContain('Plaquiste');
    expect(lignes[1].textContent).toContain('4 h, 48 h, 20 j');
    expect(lignes[1].querySelector('a')?.getAttribute('href')).toBe(
      '/administration/prestataires/platrerie',
    );
  });

  it('enregistre une entreprise puis ouvre sa fiche', async () => {
    const navigation = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    page().querySelector<HTMLButtonElement>('.page-entete button')?.click();
    fixture.detectChanges();

    saisir('#nouvelle-nom', 'Ascenseurs Girard');
    page().querySelector<HTMLInputElement>('#nouvelle-metier-ASCENSORISTE')?.click();
    saisir('#nouvelle-immediate', '4');
    saisir('#nouvelle-urgente', '24');
    saisir('#nouvelle-normale', '10');
    page().querySelector('form')?.dispatchEvent(new Event('submit'));

    const requete = http.expectOne((r) => r.method === 'POST' && r.url === '/api/intervenants');
    expect(requete.request.body).toEqual({
      nom: 'Ascenseurs Girard',
      corpsDeMetier: ['ASCENSORISTE'],
      delais: { heuresImmediate: 4, heuresUrgente: 24, joursNormale: 10 },
    });
    requete.flush({ ...PLATRERIE, id: 'girard' });
    await fixture.whenStable();

    expect(navigation).toHaveBeenCalledWith(['/administration/prestataires', 'girard']);
  });

  it('exige au moins un corps de métier, sans appeler l’API', () => {
    page().querySelector<HTMLButtonElement>('.page-entete button')?.click();
    fixture.detectChanges();
    saisir('#nouvelle-nom', 'Ascenseurs Girard');
    page().querySelector('form')?.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    http.expectNone((r) => r.method === 'POST');
    expect(page().textContent).toContain('Choisissez au moins un corps de métier.');
  });

  it('annonce le refus de l’API avec son explication', async () => {
    page().querySelector<HTMLButtonElement>('.page-entete button')?.click();
    fixture.detectChanges();
    saisir('#nouvelle-nom', 'Plâtrerie Morel');
    page().querySelector<HTMLInputElement>('#nouvelle-metier-PEINTRE')?.click();
    saisir('#nouvelle-immediate', '4');
    saisir('#nouvelle-urgente', '48');
    saisir('#nouvelle-normale', '20');
    page().querySelector('form')?.dispatchEvent(new Event('submit'));

    http
      .expectOne((r) => r.method === 'POST')
      .flush(
        { detail: 'Un intervenant porte déjà ce nom' },
        { status: 409, statusText: 'Conflict' },
      );
    await fixture.whenStable();
    fixture.detectChanges();

    expect(page().querySelector('[role="alert"]')?.textContent).toContain(
      'Un intervenant porte déjà ce nom',
    );
  });
});
