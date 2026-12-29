import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { AuthService } from './core/auth/auth.service';

/**
 * Ces tests protègent deux exigences d'accessibilité que l'analyse automatique axe-core
 * ne vérifie pas entièrement : la cible du lien d'évitement et sa position dans l'ordre du clavier.
 */
describe("Structure commune de l'application", () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  function afficher(): HTMLElement {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it("mène le lien d'évitement au contenu principal (RGAA 12.7)", () => {
    const page = afficher();

    const lien = page.querySelector('a.lien-evitement');
    const contenuPrincipal = page.querySelector('main');

    expect(lien?.getAttribute('href')).toBe('#contenu');
    expect(contenuPrincipal?.id).toBe('contenu');
  });

  it("place le lien d'évitement en premier dans l'ordre de navigation au clavier", () => {
    const page = afficher();

    const premierElementFocalisable = page.querySelector(
      'a[href], button, input, select, textarea, [tabindex]:not([tabindex="-1"])',
    );

    expect(premierElementFocalisable?.classList.contains('lien-evitement')).toBe(true);
  });

  it("n'affiche ni compte ni navigation tant que personne n'est connecté", () => {
    const page = afficher();

    expect(page.querySelector('nav[aria-label="Navigation principale"]')).toBeNull();
    expect(page.textContent).not.toContain('Se déconnecter');
  });

  function connecter(role: string): void {
    TestBed.inject(AuthService).chargerProfil().subscribe();
    TestBed.inject(HttpTestingController)
      .expectOne('/api/auth/moi')
      .flush({ identifiant: 'claire.dubois@logis-estuaire.fr', role });
  }

  function liensDeNavigation(page: HTMLElement): (string | undefined)[] {
    return Array.from(page.querySelectorAll('nav[aria-label="Navigation principale"] a')).map((a) =>
      a.textContent?.trim(),
    );
  }

  it('présente au gestionnaire connecté son rôle et les pages de son métier', () => {
    connecter('GESTIONNAIRE');
    const page = afficher();

    expect(page.querySelector('.entete__role')?.textContent).toBe('Gestionnaire');
    expect(page.querySelector('.entete__initiales')?.textContent).toBe('CD');
    expect(liensDeNavigation(page)).toEqual(['Mon espace', 'Saisir une demande']);
  });

  /** US-02 : l'interface masque la fonction que le rôle ne peut pas utiliser. */
  it('masque la saisie d’une demande à un technicien', () => {
    connecter('TECHNICIEN');
    const page = afficher();

    expect(page.querySelector('.entete__role')?.textContent).toBe('Technicien');
    expect(liensDeNavigation(page)).toEqual(['Mon espace']);
  });
});
