import { Routes } from '@angular/router';
import { Accueil } from './accueil/accueil';
import { Imports } from './administration/imports/imports';
import { JournalAudit } from './administration/journal-audit/journal-audit';
import { Utilisateurs } from './administration/utilisateurs/utilisateurs';
import { Locataires } from './administration/locataires/locataires';
import { Activation } from './activation/activation';
import { FichePrestataire } from './administration/prestataires/fiche-prestataire/fiche-prestataire';
import { Prestataires } from './administration/prestataires/prestataires';
import { Connexion } from './connexion/connexion';
import { FicheDemande } from './demandes/fiche-demande/fiche-demande';
import { SaisieDemande } from './demandes/saisie-demande/saisie-demande';
import { authGuard } from './core/auth/auth.guard';
import { PAGES_RESERVEES, roleGuard } from './core/auth/autorisations';
import { Espace } from './espace/espace';

export const routes: Routes = [
  // RGAA 8.6 : chaque page a un titre pertinent, affiché dans l'onglet du navigateur
  { path: '', component: Accueil, title: 'Accueil – Illico' },
  { path: 'connexion', component: Connexion, title: 'Connexion – Illico' },
  { path: 'espace', component: Espace, canActivate: [authGuard], title: 'Mon espace – Illico' },
  // US-02 : chaque page est réservée aux rôles que l'API autorise ; la garde évite seulement d'afficher une page refusée
  {
    path: 'demandes/nouvelle',
    component: SaisieDemande,
    canActivate: [roleGuard(PAGES_RESERVEES.saisieDemande)],
    title: 'Nouvelle demande – Illico',
  },
  // US-22 : déclarée après « nouvelle », sinon « nouvelle » serait pris pour un numéro de demande
  {
    path: 'demandes/:numero',
    component: FicheDemande,
    canActivate: [roleGuard(PAGES_RESERVEES.ficheDemande)],
    title: 'Demande – Illico',
  },
  // US-06 : historique et lancement des imports du patrimoine
  {
    path: 'administration/imports',
    component: Imports,
    canActivate: [roleGuard(PAGES_RESERVEES.imports)],
    title: 'Imports du patrimoine – Illico',
  },
  // US-08 : régie et entreprises prestataires
  {
    path: 'administration/prestataires',
    component: Prestataires,
    canActivate: [roleGuard(PAGES_RESERVEES.prestataires)],
    title: 'Régie et prestataires – Illico',
  },
  {
    path: 'administration/prestataires/:id',
    component: FichePrestataire,
    canActivate: [roleGuard(PAGES_RESERVEES.prestataires)],
    title: 'Intervenant – Illico',
  },
  // US-07 : gestion des comptes par l'administrateur
  {
    path: 'administration/utilisateurs',
    component: Utilisateurs,
    canActivate: [roleGuard(PAGES_RESERVEES.utilisateurs)],
    title: 'Utilisateurs – Illico',
  },
  // US-05 : droits des locataires sur leurs données (RGPD)
  {
    path: 'administration/locataires',
    component: Locataires,
    canActivate: [roleGuard(PAGES_RESERVEES.locataires)],
    title: 'Droits des locataires – Illico',
  },
  // US-07 : activation d'un compte depuis son lien, sans session
  { path: 'activation', component: Activation, title: 'Activation de votre compte – Illico' },
  // US-04 : journal d'audit des consultations et modifications
  {
    path: 'administration/journal-audit',
    component: JournalAudit,
    canActivate: [roleGuard(PAGES_RESERVEES.journalAudit)],
    title: 'Journal d’audit – Illico',
  },
  { path: '**', redirectTo: '' },
];
