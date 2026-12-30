import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  Router,
  RouterStateSnapshot,
  UrlTree,
  provideRouter,
} from '@angular/router';
import { Observable } from 'rxjs';
import { NAVIGATION, PAGES_RESERVEES, Role, aLeRole, roleGuard } from './autorisations';

const TOUS_LES_ROLES: readonly Role[] = [
  'LOCATAIRE',
  'GESTIONNAIRE',
  'RESPONSABLE_RESIDENCE',
  'TECHNICIEN',
  'ADMINISTRATEUR',
];

describe('Pages réservées selon le rôle (US-02)', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
  });

  /** Lance la garde de la saisie d'une demande pour un utilisateur du rôle donné, ou sans session. */
  function acces(role: Role | null): boolean | string {
    let resultat: boolean | UrlTree | undefined;
    const garde = TestBed.runInInjectionContext(() =>
      roleGuard(PAGES_RESERVEES.saisieDemande)(
        {} as ActivatedRouteSnapshot,
        {} as RouterStateSnapshot,
      ),
    ) as Observable<boolean | UrlTree>;
    garde.subscribe((r) => (resultat = r));
    const moi = TestBed.inject(HttpTestingController).expectOne('/api/auth/moi');
    if (role) {
      moi.flush({ identifiant: 'utilisateur@logis-estuaire.fr', role });
    } else {
      moi.flush(null, { status: 401, statusText: 'Unauthorized' });
    }
    return resultat instanceof UrlTree
      ? TestBed.inject(Router).serializeUrl(resultat)
      : (resultat ?? false);
  }

  it('ouvre la saisie au gestionnaire', () => {
    expect(acces('GESTIONNAIRE')).toBe(true);
  });

  it.each(['LOCATAIRE', 'RESPONSABLE_RESIDENCE', 'TECHNICIEN', 'ADMINISTRATEUR'] as const)(
    'ramène le rôle %s à son espace plutôt que d’afficher une page que l’API refuserait',
    (role) => {
      expect(acces(role)).toBe('/espace');
    },
  );

  it('renvoie à la connexion sans session', () => {
    expect(acces(null)).toBe('/connexion');
  });

  it('montre « Mon espace » à tous les rôles, et « Saisir une demande » au seul gestionnaire', () => {
    const libelles = (role: Role): string[] =>
      NAVIGATION.filter((entree) => aLeRole(role, entree.roles)).map((entree) => entree.libelle);

    for (const role of TOUS_LES_ROLES) {
      expect(libelles(role)).toContain('Mon espace');
    }
    expect(libelles('GESTIONNAIRE')).toContain('Saisir une demande');
    expect(TOUS_LES_ROLES.filter((role) => libelles(role).includes('Saisir une demande'))).toEqual([
      'GESTIONNAIRE',
    ]);
  });

  it('réserve la gestion des prestataires à l’administrateur', () => {
    const avecPrestataires = TOUS_LES_ROLES.filter((role) =>
      NAVIGATION.some(
        (entree) => entree.lien === '/administration/prestataires' && aLeRole(role, entree.roles),
      ),
    );
    expect(avecPrestataires).toEqual(['ADMINISTRATEUR']);
  });

  it('réserve les imports à l’administrateur', () => {
    const avecImports = TOUS_LES_ROLES.filter((role) =>
      NAVIGATION.some(
        (entree) => entree.lien === '/administration/imports' && aLeRole(role, entree.roles),
      ),
    );
    expect(avecImports).toEqual(['ADMINISTRATEUR']);
  });

  it('réserve le journal d’audit à l’administrateur (US-04)', () => {
    const avecJournal = TOUS_LES_ROLES.filter((role) =>
      NAVIGATION.some(
        (entree) => entree.lien === '/administration/journal-audit' && aLeRole(role, entree.roles),
      ),
    );
    expect(avecJournal).toEqual(['ADMINISTRATEUR']);
  });

  it('réserve les droits des locataires à l’administrateur (US-05)', () => {
    expect(TOUS_LES_ROLES.filter((role) => aLeRole(role, PAGES_RESERVEES.locataires))).toEqual([
      'ADMINISTRATEUR',
    ]);
  });

  it('réserve la gestion des utilisateurs à l’administrateur (US-07)', () => {
    const avecUtilisateurs = TOUS_LES_ROLES.filter((role) =>
      NAVIGATION.some(
        (entree) => entree.lien === '/administration/utilisateurs' && aLeRole(role, entree.roles),
      ),
    );
    expect(avecUtilisateurs).toEqual(['ADMINISTRATEUR']);
  });

  it('ouvre la fiche d’une demande au gestionnaire et au responsable de résidence (US-03)', () => {
    expect(TOUS_LES_ROLES.filter((role) => aLeRole(role, PAGES_RESERVEES.ficheDemande))).toEqual([
      'GESTIONNAIRE',
      'RESPONSABLE_RESIDENCE',
    ]);
  });

  it('ne reconnaît aucun rôle à un utilisateur sans profil', () => {
    expect(aLeRole(undefined, ['GESTIONNAIRE'])).toBe(false);
  });
});
