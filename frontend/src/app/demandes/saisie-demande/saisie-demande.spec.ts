import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { DemandeVue } from '../demandes.models';
import { SaisieDemande } from './saisie-demande';

const LOGEMENT = '3f1c2a6e-8b0d-4c4e-9f6a-2d7b1e5c9a10';
const RESIDENCE = '7a9d4e21-3c5b-4f8a-b1e6-0d2c9f7a4b33';

describe('Page de saisie d’une demande', () => {
  let fixture: ComponentFixture<SaisieDemande>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SaisieDemande],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();
    fixture = TestBed.createComponent(SaisieDemande);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  const page = (): HTMLElement => fixture.nativeElement as HTMLElement;

  function saisir(selecteur: string, valeur: string): void {
    const champ = page().querySelector<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>(
      selecteur,
    );
    if (!champ) {
      throw new Error(`Champ introuvable : ${selecteur}`);
    }
    champ.value = valeur;
    champ.dispatchEvent(new Event(champ instanceof HTMLSelectElement ? 'change' : 'input'));
  }

  function cocher(selecteur: string): void {
    const option = page().querySelector<HTMLInputElement>(selecteur);
    if (!option) {
      throw new Error(`Option introuvable : ${selecteur}`);
    }
    option.click();
    fixture.detectChanges();
  }

  function envoyer(): void {
    page().querySelector('form')?.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  async function rafraichir(): Promise<void> {
    await fixture.whenStable();
    fixture.detectChanges();
  }

  function remplirUneDemandeValide(): void {
    saisir('#logement', LOGEMENT);
    saisir('#description', 'Tache au plafond de la salle de bain');
    saisir('#categorie', 'PLOMBERIE');
    cocher('#urgence-URGENTE');
  }

  it('n’envoie rien et signale chaque champ manquant si le formulaire est incomplet', () => {
    envoyer();

    http.expectNone('/api/demandes');
    expect(page().querySelector('[role="alert"]')?.textContent).toContain(
      'corrigez les champs signalés',
    );
    expect(page().querySelector('#description')?.getAttribute('aria-invalid')).toBe('true');
    expect(page().querySelector('#description')?.getAttribute('aria-describedby')).toContain(
      'description-erreur',
    );
  });

  it('envoie la demande du logement avec le canal choisi par le gestionnaire', () => {
    cocher('#canal-AGENCE');
    remplirUneDemandeValide();
    envoyer();

    const requete = http.expectOne('/api/demandes');
    expect(requete.request.body).toEqual({
      canal: 'AGENCE',
      logementId: LOGEMENT,
      description: 'Tache au plafond de la salle de bain',
      categorie: 'PLOMBERIE',
      urgence: 'URGENTE',
    });
    requete.flush({ numero: '2027-000142', echeance: '2027-02-04T08:00:00Z' } as DemandeVue, {
      status: 201,
      statusText: 'Created',
    });
  });

  /** Pour une partie commune, l'identifiant du logement n'est ni demandé ni envoyé. */
  it('demande la résidence et la partie commune quand le problème n’est pas dans un logement', () => {
    cocher('#lieu-partie-commune');

    expect(page().querySelector('#logement')).toBeNull();
    saisir('#residence', RESIDENCE);
    saisir('#partie-commune', 'Hall du bâtiment B');
    saisir('#description', 'Plafond du hall qui goutte');
    saisir('#categorie', 'PARTIES_COMMUNES');
    envoyer();

    const corps = http.expectOne('/api/demandes').request.body as Record<string, unknown>;
    expect(corps['residenceId']).toBe(RESIDENCE);
    expect(corps['partieCommune']).toBe('Hall du bâtiment B');
    expect(corps).not.toHaveProperty('logementId');
  });

  it('affiche le numéro et l’échéance à communiquer au locataire, et y place le focus', async () => {
    remplirUneDemandeValide();
    envoyer();

    http
      .expectOne('/api/demandes')
      .flush({ numero: '2027-000142', echeance: '2027-02-04T08:00:00Z' } as DemandeVue, {
        status: 201,
        statusText: 'Created',
      });
    await rafraichir();

    const confirmation = page().querySelector('#titre-confirmation');
    expect(confirmation?.textContent).toContain('2027-000142');
    expect(page().textContent).toContain('jeudi 4 février 2027');
    expect(document.activeElement).toBe(confirmation);
  });

  it('affiche le message du domaine quand la demande est refusée', async () => {
    remplirUneDemandeValide();
    envoyer();

    http
      .expectOne('/api/demandes')
      .flush(
        { detail: 'Une demande concerne soit un logement, soit une partie commune' },
        { status: 400, statusText: 'Bad Request' },
      );
    await rafraichir();

    const alerte = page().querySelector('[role="alert"]');
    expect(alerte?.textContent).toContain('soit un logement, soit une partie commune');
    expect(document.activeElement).toBe(alerte);
  });

  it('remet un formulaire vide pour l’appel suivant', async () => {
    remplirUneDemandeValide();
    envoyer();
    http
      .expectOne('/api/demandes')
      .flush({ numero: '2027-000142', echeance: '2027-02-04T08:00:00Z' } as DemandeVue, {
        status: 201,
        statusText: 'Created',
      });
    await rafraichir();

    page().querySelector<HTMLButtonElement>('.confirmation button')?.click();
    await rafraichir();

    expect(page().querySelector<HTMLTextAreaElement>('#description')?.value).toBe('');
    expect(document.activeElement?.id).toBe('titre-saisie');
  });
});
