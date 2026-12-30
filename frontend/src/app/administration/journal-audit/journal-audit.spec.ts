import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EntreeAudit, PageJournalAudit } from './journal-audit.models';
import { JournalAudit } from './journal-audit';

const CONSULTATION: EntreeAudit = {
  survenueLe: '2027-02-03T09:15:00Z',
  auteur: 'claire.dubois@logis-estuaire.fr',
  auteurRole: 'GESTIONNAIRE',
  action: 'CONSULTATION_DEMANDE',
  actionLibelle: 'Consultation de la demande',
  objetType: 'DEMANDE',
  objetReference: '2027-000142',
};

function page(entrees: EntreeAudit[], numero = 0, nombreDePages = 1): PageJournalAudit {
  return { entrees, page: numero, nombreDePages, nombreDEntrees: entrees.length * nombreDePages };
}

describe('Journal d’audit (US-04)', () => {
  let fixture: ComponentFixture<JournalAudit>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [JournalAudit],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(JournalAudit);
  });

  afterEach(() => http.verify());

  const ecran = (): HTMLElement => fixture.nativeElement as HTMLElement;

  async function repondre(url: string, reponse: PageJournalAudit): Promise<void> {
    http.expectOne(url).flush(reponse);
    await fixture.whenStable();
    fixture.detectChanges();
  }

  async function saisir(id: string, valeur: string): Promise<void> {
    const champ = ecran().querySelector<HTMLInputElement>(`#${id}`)!;
    champ.value = valeur;
    champ.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  function cliquer(texte: string): void {
    const bouton = Array.from(ecran().querySelectorAll('button')).find(
      (b) => b.textContent?.trim() === texte,
    )!;
    bouton.click();
    fixture.detectChanges();
  }

  it('présente chaque entrée : date, auteur et rôle, action, objet', async () => {
    fixture.detectChanges();
    await repondre('/api/audit?page=0', page([CONSULTATION]));

    const ligne = ecran().querySelector('tbody tr')!.textContent!;
    expect(ligne).toContain('03/02/2027 10:15:00');
    expect(ligne).toContain('claire.dubois@logis-estuaire.fr');
    expect(ligne).toContain('Gestionnaire');
    expect(ligne).toContain('Consultation de la demande');
    expect(ligne).toContain('Demande 2027-000142');
    expect(ecran().querySelector('[role="status"]')!.textContent).toContain('1 entrée.');
  });

  it('n’offre aucun moyen de modifier ou de supprimer une entrée', async () => {
    fixture.detectChanges();
    await repondre('/api/audit?page=0', page([CONSULTATION]));

    expect(ecran().querySelector('tbody button, tbody a, tbody input')).toBeNull();
  });

  it('envoie les seuls critères remplis, et revient à la première page', async () => {
    fixture.detectChanges();
    await repondre('/api/audit?page=0', page([CONSULTATION]));
    await saisir('filtre-auteur', ' claire ');
    await saisir('filtre-du', '2027-02-01');

    cliquer('Rechercher');

    await repondre('/api/audit?page=0&du=2027-02-01&auteur=claire', page([CONSULTATION]));
    cliquer('Effacer les filtres');
    await repondre('/api/audit?page=0', page([]));
    expect(ecran().textContent).toContain('Aucune entrée ne correspond à cette recherche.');
  });

  it('refuse une période dont le début suit la fin, sans appeler l’API', async () => {
    fixture.detectChanges();
    await repondre('/api/audit?page=0', page([CONSULTATION]));
    await saisir('filtre-du', '2027-03-01');
    await saisir('filtre-au', '2027-02-01');

    cliquer('Rechercher');

    const erreur = ecran().querySelector('#erreur-periode')!;
    expect(erreur.textContent).toContain('La date de début doit précéder la date de fin.');
    expect(ecran().querySelector('#filtre-du')!.getAttribute('aria-describedby')).toBe(
      'filtre-du-aide erreur-periode',
    );
    http.expectNone((requete) => requete.url === '/api/audit');
  });

  it('passe d’une page à l’autre en gardant les critères de la recherche', async () => {
    fixture.detectChanges();
    await repondre('/api/audit?page=0', page([CONSULTATION]));
    await saisir('filtre-demande', '2027-000142');
    cliquer('Rechercher');
    await repondre('/api/audit?page=0&demande=2027-000142', page([CONSULTATION], 0, 3));
    expect(ecran().textContent).toContain('Page 1 sur 3');

    cliquer('Page suivante');

    await repondre('/api/audit?page=1&demande=2027-000142', page([CONSULTATION], 1, 3));
    expect(ecran().textContent).toContain('Page 2 sur 3');
  });

  it('distingue une action d’une tâche automatique', async () => {
    fixture.detectChanges();
    await repondre(
      '/api/audit?page=0',
      page([{ ...CONSULTATION, auteur: 'système', auteurRole: null }]),
    );

    expect(ecran().querySelector('tbody tr')!.textContent).toContain('Tâche automatique');
  });

  it('explique un refus de l’API', async () => {
    fixture.detectChanges();
    http.expectOne('/api/audit?page=0').flush(null, { status: 403, statusText: 'Forbidden' });
    await fixture.whenStable();
    fixture.detectChanges();

    expect(ecran().querySelector('[role="alert"]')!.textContent).toContain(
      'Votre compte ne permet pas de consulter le journal d’audit.',
    );
  });
});
