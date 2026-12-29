import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RapportImport } from './imports.models';
import { Imports } from './imports';

const REUSSI: RapportImport = {
  id: 'r1',
  demarreLe: '2027-02-01T01:00:00Z',
  fichier: 'export_patrimoine_20270201.csv',
  statut: 'REUSSI',
  statutLibelle: 'Réussi',
  lignesLues: 20,
  lignesCreees: 19,
  lignesMisesAJour: 0,
  lignesRejetees: 1,
  motif: null,
  anomalies: [
    { numeroLigne: 21, motif: 'Type de logement inconnu, T1 à T6 attendu (colonne type_logement)' },
  ],
};

const REFUSE: RapportImport = {
  ...REUSSI,
  id: 'r2',
  demarreLe: '2027-02-02T01:00:00Z',
  statut: 'REFUSE',
  statutLibelle: 'Refusé',
  lignesCreees: 0,
  lignesRejetees: 6,
  motif: '6 lignes sur 20 sont en anomalie, au-delà du seuil de 5 %',
};

describe('Imports du patrimoine (US-06)', () => {
  let fixture: ComponentFixture<Imports>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Imports],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Imports);
  });

  afterEach(() => http.verify());

  const page = (): HTMLElement => fixture.nativeElement as HTMLElement;

  async function afficher(rapports: RapportImport[]): Promise<void> {
    fixture.detectChanges();
    http.expectOne('/api/imports').flush(rapports);
    await fixture.whenStable();
    fixture.detectChanges();
  }

  it('présente chaque import avec son issue écrite et ses compteurs', async () => {
    await afficher([REUSSI]);

    const ligne = page().querySelector('tbody tr');
    expect(ligne?.querySelector('th[scope="row"]')?.textContent).toContain('1 février 2027');
    expect(ligne?.querySelector('.pastille')?.textContent).toBe('Réussi');
    expect(
      Array.from(ligne?.querySelectorAll('td.nombre') ?? []).map((c) => c.textContent),
    ).toEqual(['20', '19', '0', '1']);
  });

  it('montre le détail d’un import : motif et lignes écartées, sans aucune donnée personnelle', async () => {
    await afficher([REFUSE, REUSSI]);

    const boutons = page().querySelectorAll<HTMLButtonElement>('tbody button');
    boutons[1].click();
    fixture.detectChanges();

    expect(boutons[1].getAttribute('aria-expanded')).toBe('true');
    expect(page().querySelector('#detail-import')?.textContent).toContain('Ligne 21');
    expect(page().querySelector('#detail-import')?.textContent).toContain('colonne type_logement');

    boutons[0].click();
    fixture.detectChanges();
    expect(page().querySelector('#detail-import')?.textContent).toContain(
      'au-delà du seuil de 5 %',
    );
  });

  it('lance un import, l’ajoute en tête de l’historique et annonce son résultat', async () => {
    await afficher([REUSSI]);

    page().querySelector<HTMLButtonElement>('.page-entete button')?.click();
    fixture.detectChanges();
    expect(page().querySelector('.page-entete button')?.hasAttribute('disabled')).toBe(true);

    const lancement = http.expectOne((r) => r.method === 'POST' && r.url === '/api/imports');
    lancement.flush(REFUSE);
    await fixture.whenStable();
    fixture.detectChanges();

    expect(page().querySelectorAll('tbody tr')).toHaveLength(2);
    expect(page().querySelector('tbody tr .pastille')?.textContent).toBe('Refusé');
    expect(page().querySelector('[role="status"]')?.textContent).toContain(
      'Aucune donnée n’a été modifiée',
    );
  });

  it('indique quand aucun import n’a encore eu lieu', async () => {
    await afficher([]);

    expect(page().textContent).toContain('Aucun import pour l’instant.');
  });

  it('annonce une panne de l’API', async () => {
    fixture.detectChanges();
    http.expectOne('/api/imports').flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();
    fixture.detectChanges();

    expect(page().querySelector('[role="alert"]')?.textContent).toContain(
      'momentanément indisponible',
    );
  });
});
