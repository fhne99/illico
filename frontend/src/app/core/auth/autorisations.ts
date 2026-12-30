import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map, of } from 'rxjs';
import { AuthService } from './auth.service';

/** Les cinq rôles d'Illico (US-02), avec les mêmes codes que l'API. */
export type Role =
  'LOCATAIRE' | 'GESTIONNAIRE' | 'RESPONSABLE_RESIDENCE' | 'TECHNICIEN' | 'ADMINISTRATEUR';

/**
 * Pages réservées, et les rôles qui y ont accès. C'est la matrice des autorisations de l'API
 * (MatriceAutorisationsTest), vue depuis l'interface : une page n'est proposée qu'aux rôles
 * que l'API autorisera. Elle ne protège rien à elle seule : l'API reste seule juge.
 */
export const PAGES_RESERVEES = {
  saisieDemande: ['GESTIONNAIRE'],
  // US-03 : le responsable de résidence consulte les demandes de sa résidence, en lecture seule
  ficheDemande: ['GESTIONNAIRE', 'RESPONSABLE_RESIDENCE'],
  imports: ['ADMINISTRATEUR'],
  prestataires: ['ADMINISTRATEUR'],
  // US-04 : le journal d'audit, en lecture seule
  journalAudit: ['ADMINISTRATEUR'],
  // US-07 : gestion des comptes
  utilisateurs: ['ADMINISTRATEUR'],
  // US-05 : droits des locataires sur leurs données (RGPD)
  locataires: ['ADMINISTRATEUR'],
} as const satisfies Record<string, readonly Role[]>;

export interface EntreeNavigation {
  libelle: string;
  lien: string;
  roles: readonly Role[];
}

/** Navigation principale : chacun ne voit que les pages de son métier. */
export const NAVIGATION: readonly EntreeNavigation[] = [
  {
    libelle: 'Mon espace',
    lien: '/espace',
    roles: ['LOCATAIRE', 'GESTIONNAIRE', 'RESPONSABLE_RESIDENCE', 'TECHNICIEN', 'ADMINISTRATEUR'],
  },
  {
    libelle: 'Saisir une demande',
    lien: '/demandes/nouvelle',
    roles: PAGES_RESERVEES.saisieDemande,
  },
  { libelle: 'Imports', lien: '/administration/imports', roles: PAGES_RESERVEES.imports },
  {
    libelle: 'Prestataires',
    lien: '/administration/prestataires',
    roles: PAGES_RESERVEES.prestataires,
  },
  {
    libelle: 'Utilisateurs',
    lien: '/administration/utilisateurs',
    roles: PAGES_RESERVEES.utilisateurs,
  },
  {
    libelle: 'Locataires',
    lien: '/administration/locataires',
    roles: PAGES_RESERVEES.locataires,
  },
  {
    libelle: 'Journal d’audit',
    lien: '/administration/journal-audit',
    roles: PAGES_RESERVEES.journalAudit,
  },
];

export function aLeRole(role: string | undefined, roles: readonly Role[]): boolean {
  return role !== undefined && (roles as readonly string[]).includes(role);
}

/**
 * Réserve une page à certains rôles. Sans session, mène à la connexion ;
 * avec un autre rôle, ramène à « Mon espace » plutôt que d'afficher une page que l'API refuserait.
 */
export function roleGuard(roles: readonly Role[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const profil$ = auth.estConnecte() ? of(auth.profil()) : auth.chargerProfil();
    return profil$.pipe(
      map((profil) => {
        if (!profil) {
          return router.createUrlTree(['/connexion']);
        }
        return aLeRole(profil.role, roles) ? true : router.createUrlTree(['/espace']);
      }),
    );
  };
}
