import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FicheLocataire, Situation } from './locataires.models';
import { Locataires } from './locataires';

const LEMOINE: FicheLocataire = {
  id: 'l1',
  code: 'LOC-0142',
  civilite: 'Mme',
  nom: 'Lemoine',
  prenom: 'Odette',
  telephone: '0639980001',
  email: 'odette.lemoine@exemple.fr',
  enPlace: false,
  logement: {
    code: 'CLF-023',
    residence: 'Le Clos Fleuri',
    adresse: '12 rue des Lilas, 33700 Mérignac',
    batiment: null,
    etage: '2',
    porte: '23',
  },
};

const BERNARD: FicheLocataire = {
  ...LEMOINE,
  id: 'l2',
  code: 'LOC-0201',
  nom: 'Bernard',
  prenom: 'Louis',
  civilite: 'M.',
  enPlace: true,
};

describe('Droits des locataires (US-05)', () => {
  let fixture: ComponentFixture<Locataires>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Locataires],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Locataires);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  const ecran = (): HTMLElement => fixture.nativeElement as HTMLElement;

  async function stabiliser(): Promise<void> {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  function bouton(texte: string): HTMLButtonElement {
    return Array.from(ecran().querySelectorAll('button')).find((b) =>
      b.textContent?.trim().startsWith(texte),
    )!;
  }

  async function saisir(id: string, valeur: string): Promise<void> {
    const champ = ecran().querySelector<HTMLInputElement>(`#${id}`)!;
    champ.value = valeur;
    champ.dispatchEvent(new Event('input'));
    await stabiliser();
  }

  async function ouvrirLaFiche(
    fiche: FicheLocataire,
    situation: Partial<Situation> = {},
  ): Promise<void> {
    await saisir('recherche-locataire', 'lemo');
    bouton('Rechercher').click();
    http.expectOne('/api/locataires?recherche=lemo').flush([fiche]);
    await stabiliser();
    bouton('Ouvrir').click();
    http
      .expectOne(`/api/locataires/${fiche.id}`)
      .flush({ locataire: fiche, nombreDeDemandes: 2, aUnCompte: true, ...situation });
    await stabiliser();
  }

  it('demande au moins deux caractères avant de chercher', async () => {
    await saisir('recherche-locataire', 'l');
    bouton('Rechercher').click();
    await stabiliser();

    expect(ecran().querySelector('#recherche-erreur')!.textContent).toContain(
      'au moins deux caractères',
    );
    http.expectNone((requete) => requete.url === '/api/locataires');
  });

  it('présente la fiche et ce qu’un effacement toucherait', async () => {
    await ouvrirLaFiche(LEMOINE);

    expect(document.activeElement?.id).toBe('titre-fiche');
    const fiche = ecran().querySelector('.locataires__fiche')!.textContent!;
    expect(fiche).toContain('Mme Odette Lemoine');
    expect(fiche).toContain('Bail terminé');
    expect(fiche).toContain('2 demande(s) rattachée(s) ; un compte Illico');
  });

  it('n’offre pas l’effacement tant que le bail court, et explique pourquoi', async () => {
    await ouvrirLaFiche(BERNARD);

    expect(bouton('Effacer ses données')).toBeUndefined();
    expect(ecran().textContent).toContain('L’effacement n’est pas possible tant que le bail court');
  });

  it('télécharge l’export sous le nom proposé par le serveur', async () => {
    await ouvrirLaFiche(LEMOINE);
    const clic = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => undefined);
    URL.createObjectURL = vi.fn(() => 'blob:export');
    URL.revokeObjectURL = vi.fn();

    bouton('Exporter ses données').click();
    http.expectOne('/api/locataires/l1/export').flush(new Blob(['{}']), {
      headers: { 'Content-Disposition': 'attachment; filename="donnees-LOC-0142.json"' },
    });
    await stabiliser();

    expect(clic).toHaveBeenCalled();
    expect(ecran().querySelector('[role="status"]')!.textContent).toContain(
      'donnees-LOC-0142.json',
    );
    clic.mockRestore();
  });

  it('exige le code du locataire avant d’effacer, puis annonce le résultat', async () => {
    await ouvrirLaFiche(LEMOINE);
    bouton('Effacer ses données').click();
    await stabiliser();
    expect(document.activeElement?.id).toBe('titre-effacement');

    await saisir('confirmation-code', 'LOC-0201');
    bouton('Effacer définitivement').click();
    await stabiliser();
    expect(ecran().textContent).toContain('Le code saisi ne correspond pas');
    http.expectNone('/api/locataires/l1/effacement');

    await saisir('confirmation-code', 'loc-0142');
    bouton('Effacer définitivement').click();
    const requete = http.expectOne('/api/locataires/l1/effacement');
    expect(requete.request.body).toEqual({ confirmation: 'loc-0142' });
    requete.flush({ code: 'LOC-0142', demandesAnonymisees: 2, compteSupprime: true });
    await stabiliser();

    expect(ecran().querySelector('[role="status"]')!.textContent).toContain(
      'Données du locataire LOC-0142 effacées : 2 demande(s) anonymisée(s), compte Illico supprimé.',
    );
    expect(ecran().querySelector('.locataires__fiche')).toBeNull();
  });

  it('affiche le refus du serveur', async () => {
    await ouvrirLaFiche(LEMOINE);
    bouton('Effacer ses données').click();
    await stabiliser();
    await saisir('confirmation-code', 'LOC-0142');
    bouton('Effacer définitivement').click();

    http
      .expectOne('/api/locataires/l1/effacement')
      .flush(
        { detail: 'Ce locataire est toujours titulaire de son bail.' },
        { status: 409, statusText: 'Conflict' },
      );
    await stabiliser();

    expect(ecran().querySelector('.message-erreur')!.textContent).toContain('toujours titulaire');
  });
});
