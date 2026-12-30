import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Activation } from './activation';

const INVITATION = {
  identifiant: 'julie.morel@logis-estuaire.fr',
  roleLibelle: 'Gestionnaire',
  cleSecondFacteur: 'JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP',
  adresseEnrolement: 'otpauth://totp/Illico:julie?secret=JBSWY3DPEHPK3PXP&issuer=Illico',
};

describe('Activation d’un compte (US-07)', () => {
  let fixture: ComponentFixture<Activation>;
  let http: HttpTestingController;

  async function ouvrir(adresse: string): Promise<void> {
    history.replaceState(null, '', adresse);
    await TestBed.configureTestingModule({
      imports: [Activation],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Activation);
    fixture.detectChanges();
  }

  afterEach(() => http.verify());

  const ecran = (): HTMLElement => fixture.nativeElement as HTMLElement;

  async function afficherInvitation(): Promise<void> {
    await ouvrir('/activation#jeton-du-lien');
    const requete = http.expectOne('/api/activation/invitation');
    expect(requete.request.body).toEqual({ jeton: 'jeton-du-lien' });
    requete.flush(INVITATION);
    await fixture.whenStable();
    fixture.detectChanges();
  }

  async function saisir(id: string, valeur: string): Promise<void> {
    const champ = ecran().querySelector<HTMLInputElement>(`#${id}`)!;
    champ.value = valeur;
    champ.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  async function activer(): Promise<void> {
    ecran().querySelector<HTMLButtonElement>('button[type="submit"]')!.click();
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  it('efface le jeton de l’adresse et présente le compte et sa clé', async () => {
    await afficherInvitation();

    expect(window.location.hash).toBe('');
    expect(ecran().textContent).toContain('julie.morel@logis-estuaire.fr');
    expect(ecran().querySelector('code')!.textContent).toBe(
      'JBSW Y3DP EHPK 3PXP JBSW Y3DP EHPK 3PXP',
    );
  });

  it('vérifie la saisie avant tout envoi', async () => {
    await afficherInvitation();
    await saisir('mot-de-passe', 'trop court');
    await saisir('confirmation', 'autre chose');
    await activer();

    expect(ecran().textContent).toContain('au moins 12 caractères');
    expect(ecran().textContent).toContain('Saisissez le même mot de passe');
    expect(ecran().textContent).toContain('Le code est composé de 6 chiffres.');
    http.expectNone('/api/activation');
  });

  it('active le compte puis mène à la connexion', async () => {
    await afficherInvitation();
    await saisir('mot-de-passe', 'trois mots longs suffisent');
    await saisir('confirmation', 'trois mots longs suffisent');
    await saisir('code', '123456');
    await activer();

    const requete = http.expectOne('/api/activation');
    expect(requete.request.body).toEqual({
      jeton: 'jeton-du-lien',
      motDePasse: 'trois mots longs suffisent',
      code: '123456',
    });
    requete.flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();
    fixture.detectChanges();

    expect(ecran().querySelector('h1')!.textContent).toContain('Votre compte est activé');
    expect(ecran().querySelector('a[href="/connexion"]')).not.toBeNull();
  });

  it('garde le formulaire et explique un code refusé', async () => {
    await afficherInvitation();
    await saisir('mot-de-passe', 'trois mots longs suffisent');
    await saisir('confirmation', 'trois mots longs suffisent');
    await saisir('code', '000000');
    await activer();

    http
      .expectOne('/api/activation')
      .flush({ detail: 'Ce code ne correspond pas.' }, { status: 400, statusText: 'Bad Request' });
    await fixture.whenStable();
    fixture.detectChanges();

    expect(ecran().querySelector('[role="alert"]')!.textContent).toContain(
      'Ce code ne correspond pas.',
    );
    expect(ecran().querySelector('form')).not.toBeNull();
  });

  it('explique qu’un lien déjà utilisé ou expiré n’est plus valable', async () => {
    await ouvrir('/activation#lien-perime');
    http
      .expectOne('/api/activation/invitation')
      .flush({ detail: '' }, { status: 410, statusText: 'Gone' });
    await fixture.whenStable();
    fixture.detectChanges();

    expect(ecran().querySelector('h1')!.textContent).toContain('Lien non valable');
    expect(ecran().textContent).toContain('demandez-en un nouveau à votre administrateur');
  });

  it('refuse un lien sans jeton sans interroger le serveur', async () => {
    await ouvrir('/activation');

    expect(ecran().textContent).toContain('Ce lien d’activation est incomplet');
  });
});
