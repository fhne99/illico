import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from '../core/auth/auth.service';
import { Espace } from './espace';

describe('Mon espace, selon le rôle (US-02)', () => {
  let fixture: ComponentFixture<Espace>;

  async function afficherPour(role: string): Promise<HTMLElement> {
    await TestBed.configureTestingModule({
      imports: [Espace],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();
    TestBed.inject(AuthService).chargerProfil().subscribe();
    TestBed.inject(HttpTestingController)
      .expectOne('/api/auth/moi')
      .flush({ identifiant: 'claire.dubois@logis-estuaire.fr', role });
    fixture = TestBed.createComponent(Espace);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('propose au gestionnaire de saisir une demande et d’en ouvrir une', async () => {
    const page = await afficherPour('GESTIONNAIRE');

    expect(page.querySelector('.surtitre')?.textContent).toBe('Gestionnaire');
    expect(page.querySelector('a[href="/demandes/nouvelle"]')).not.toBeNull();
    expect(page.querySelector('label[for="numero-demande"]')).not.toBeNull();
  });

  it('masque ces fonctions à un technicien', async () => {
    const page = await afficherPour('TECHNICIEN');

    expect(page.querySelector('a[href="/demandes/nouvelle"]')).toBeNull();
    expect(page.querySelector('#numero-demande')).toBeNull();
    expect(page.textContent).toContain('Votre espace arrive bientôt');
  });

  it('mène l’administrateur aux imports du patrimoine, sans les fonctions du gestionnaire', async () => {
    const page = await afficherPour('ADMINISTRATEUR');
    TestBed.inject(HttpTestingController).expectOne('/api/comptes').flush([]);

    expect(page.querySelector('a[href="/administration/imports"]')).not.toBeNull();
    // US-04 : et au journal d'audit
    expect(page.querySelector('a[href="/administration/journal-audit"]')).not.toBeNull();
    // US-07 : et aux utilisateurs
    expect(page.querySelector('a[href="/administration/utilisateurs"]')).not.toBeNull();
    // US-05 : et aux droits des locataires
    expect(page.querySelector('a[href="/administration/locataires"]')).not.toBeNull();
    expect(page.querySelector('a[href="/demandes/nouvelle"]')).toBeNull();
  });

  /** US-03 : le responsable de résidence ouvre les demandes de sa résidence, sans pouvoir en saisir. */
  it('propose au responsable de résidence d’ouvrir une demande, sans la saisie', async () => {
    const page = await afficherPour('RESPONSABLE_RESIDENCE');

    expect(page.querySelector('#numero-demande')).not.toBeNull();
    expect(page.textContent).toContain('Vous consultez les demandes de votre résidence.');
    expect(page.querySelector('a[href="/demandes/nouvelle"]')).toBeNull();
  });

  it('signale un numéro mal formé, relié à son champ', async () => {
    const page = await afficherPour('GESTIONNAIRE');
    const champ = page.querySelector<HTMLInputElement>('#numero-demande');
    if (!champ) {
      throw new Error('Champ du numéro introuvable');
    }
    champ.value = '142';
    champ.dispatchEvent(new Event('input'));
    page.querySelector('form')?.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    expect(champ.getAttribute('aria-invalid')).toBe('true');
    expect(champ.getAttribute('aria-describedby')).toContain('numero-demande-erreur');
  });

  it('ouvre la fiche de la demande demandée', async () => {
    const page = await afficherPour('GESTIONNAIRE');
    const navigation = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const champ = page.querySelector<HTMLInputElement>('#numero-demande');
    if (!champ) {
      throw new Error('Champ du numéro introuvable');
    }
    champ.value = ' 2027-000142 ';
    champ.dispatchEvent(new Event('input'));
    page.querySelector('form')?.dispatchEvent(new Event('submit'));

    expect(navigation).toHaveBeenCalledWith(['/demandes', '2027-000142']);
  });

  /** US-07 : l'administrateur voit dès son arrivée combien de comptes sont à vérifier. */
  it('signale à l’administrateur les comptes inactifs depuis 90 jours', async () => {
    const page = await afficherPour('ADMINISTRATEUR');
    const compte = { aSignaler: true };
    TestBed.inject(HttpTestingController)
      .expectOne('/api/comptes')
      .flush([compte, { aSignaler: false }, compte]);
    fixture.detectChanges();

    expect(page.textContent).toContain('2 comptes inactifs depuis 90 jours sont à vérifier.');
  });
});
