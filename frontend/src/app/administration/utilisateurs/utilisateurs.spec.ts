import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AuthService } from '../../core/auth/auth.service';
import { Compte } from './utilisateurs.models';
import { Utilisateurs } from './utilisateurs';

const ADMIN: Compte = {
  id: 'a1',
  identifiant: 'admin.si@logis-estuaire.fr',
  role: 'ADMINISTRATEUR',
  roleLibelle: 'Administrateur',
  codeResidence: null,
  statut: 'ACTIF',
  derniereConnexion: '2027-02-03T09:15:00Z',
  joursSansConnexion: 0,
  aSignaler: false,
};

const ANCIEN: Compte = {
  ...ADMIN,
  id: 'c1',
  identifiant: 'paul.martin@logis-estuaire.fr',
  role: 'GESTIONNAIRE',
  roleLibelle: 'Gestionnaire',
  derniereConnexion: '2026-10-01T09:00:00Z',
  joursSansConnexion: 125,
  aSignaler: true,
};

const EN_ATTENTE: Compte = {
  ...ADMIN,
  id: 'c2',
  identifiant: 'julie.morel@logis-estuaire.fr',
  role: 'GESTIONNAIRE',
  roleLibelle: 'Gestionnaire',
  statut: 'EN_ATTENTE_ACTIVATION',
  derniereConnexion: null,
  joursSansConnexion: null,
};

describe('Utilisateurs (US-07)', () => {
  let fixture: ComponentFixture<Utilisateurs>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Utilisateurs],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    TestBed.inject(AuthService).chargerProfil().subscribe();
    http
      .expectOne('/api/auth/moi')
      .flush({ identifiant: ADMIN.identifiant, role: 'ADMINISTRATEUR' });
    fixture = TestBed.createComponent(Utilisateurs);
  });

  afterEach(() => http.verify());

  const ecran = (): HTMLElement => fixture.nativeElement as HTMLElement;

  async function afficher(comptes: Compte[]): Promise<void> {
    fixture.detectChanges();
    http.expectOne('/api/comptes').flush(comptes);
    await fixture.whenStable();
    fixture.detectChanges();
  }

  function bouton(texte: string): HTMLButtonElement {
    return Array.from(ecran().querySelectorAll('button')).find((b) =>
      b.textContent?.trim().startsWith(texte),
    )!;
  }

  async function cliquer(texte: string): Promise<void> {
    bouton(texte).click();
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  async function saisir(id: string, valeur: string): Promise<void> {
    const champ = ecran().querySelector<HTMLInputElement | HTMLSelectElement>(`#${id}`)!;
    champ.value = valeur;
    champ.dispatchEvent(new Event(champ instanceof HTMLSelectElement ? 'change' : 'input'));
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  it('signale les comptes inactifs depuis 90 jours et permet de n’afficher qu’eux', async () => {
    await afficher([ANCIEN, ADMIN, EN_ATTENTE]);

    expect(ecran().textContent).toContain('1 compte n’a servi à aucune connexion');
    expect(ecran().querySelector('.pastille--A_VERIFIER')!.textContent).toContain(
      'Inactif depuis 125 jours',
    );
    ecran().querySelector<HTMLInputElement>('input[type="checkbox"]')!.click();
    fixture.detectChanges();

    expect(ecran().querySelectorAll('tbody tr').length).toBe(1);
  });

  it('ne propose à l’administrateur aucune action sur son propre compte', async () => {
    await afficher([ADMIN]);

    const ligne = ecran().querySelector('tbody tr')!;
    expect(ligne.textContent).toContain('Votre compte');
    expect(ligne.querySelector('button')).toBeNull();
  });

  it('crée un compte et annonce l’envoi du lien d’activation', async () => {
    await afficher([ADMIN]);
    await cliquer('Créer un compte');
    expect(document.activeElement?.id).toBe('titre-panneau');

    await cliquer('Créer et envoyer le lien');
    expect(ecran().querySelector('#compte-identifiant')!.getAttribute('aria-invalid')).toBe('true');
    expect(ecran().textContent).toContain('Choisissez un rôle.');

    await saisir('compte-identifiant', 'julie.morel@logis-estuaire.fr');
    await saisir('compte-role', 'RESPONSABLE_RESIDENCE');
    await cliquer('Créer et envoyer le lien');
    expect(ecran().textContent).toContain('doit être rattaché à sa résidence');
    await saisir('compte-residence', 'CLF');
    await cliquer('Créer et envoyer le lien');

    const requete = http.expectOne('/api/comptes');
    expect(requete.request.body).toEqual({
      identifiant: 'julie.morel@logis-estuaire.fr',
      role: 'RESPONSABLE_RESIDENCE',
      codeResidence: 'CLF',
    });
    requete.flush({ compte: { ...EN_ATTENTE, codeResidence: 'CLF' }, lienEnvoye: true });
    fixture.detectChanges();

    expect(ecran().querySelector('[role="status"]')!.textContent).toContain(
      'un lien d’activation, valable 7 jours, a été envoyé à julie.morel@logis-estuaire.fr',
    );
    expect(ecran().textContent).toContain('résidence CLF');
  });

  it('affiche le refus du serveur, par exemple un technicien inconnu des prestataires', async () => {
    await afficher([ADMIN]);
    await cliquer('Créer un compte');
    await saisir('compte-identifiant', 'inconnu@plomberie.fr');
    await saisir('compte-role', 'TECHNICIEN');
    expect(ecran().textContent).toContain('doit déjà figurer dans la fiche de son entreprise');
    await cliquer('Créer et envoyer le lien');

    http
      .expectOne('/api/comptes')
      .flush(
        { detail: 'Cette adresse n’est celle d’aucun technicien.' },
        { status: 400, statusText: 'Bad Request' },
      );
    fixture.detectChanges();

    expect(ecran().querySelector('[role="alert"]')!.textContent).toContain('aucun technicien');
  });

  it('demande confirmation avant de désactiver un compte', async () => {
    await afficher([ADMIN, ANCIEN]);
    await cliquer('Désactiver');
    expect(ecran().textContent).toContain(
      'Désactiver le compte de paul.martin@logis-estuaire.fr ?',
    );

    await cliquer('Désactiver le compte');

    http
      .expectOne('/api/comptes/c1/desactivation')
      .flush({ ...ANCIEN, statut: 'DESACTIVE', aSignaler: false, joursSansConnexion: null });
    fixture.detectChanges();
    expect(ecran().querySelector('[role="status"]')!.textContent).toContain(
      'il ne peut plus se connecter',
    );
    expect(ecran().textContent).toContain('Désactivé');
  });

  it('modifie le rôle d’un compte', async () => {
    await afficher([ADMIN, ANCIEN]);
    await cliquer('Modifier');
    await saisir('compte-role', 'TECHNICIEN');
    await cliquer('Enregistrer');

    http
      .expectOne('/api/comptes/c1')
      .flush({ ...ANCIEN, role: 'TECHNICIEN', roleLibelle: 'Technicien' });
    fixture.detectChanges();

    expect(ecran().textContent).toContain('Technicien');
  });

  it('renvoie un lien et prévient si le mail n’est pas parti', async () => {
    await afficher([ADMIN, EN_ATTENTE]);

    bouton('Renvoyer le lien').click();
    http
      .expectOne('/api/comptes/c2/lien-activation')
      .flush({ compte: EN_ATTENTE, lienEnvoye: false });
    fixture.detectChanges();

    expect(ecran().querySelector('[role="status"]')!.textContent).toContain(
      'le mail n’a pas pu partir',
    );
  });
});
