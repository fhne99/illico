/** Échanges avec l'API des demandes (module demandes du back-end). */

export type Canal = 'TELEPHONE' | 'ACCUEIL' | 'RESPONSABLE_RESIDENCE';
export type Categorie =
  | 'PLOMBERIE'
  | 'CHAUFFAGE'
  | 'ELECTRICITE'
  | 'MENUISERIE'
  | 'SERRURERIE'
  | 'ASCENSEUR'
  | 'PARTIES_COMMUNES'
  | 'NUISIBLES'
  | 'AUTRE';
export type Urgence = 'IMMEDIATE' | 'URGENTE' | 'NORMALE';

/** Saisie pour le compte d'un locataire : soit un logement, soit une partie commune. */
export interface SaisieDemande {
  canal: Canal;
  logementId?: string;
  residenceId?: string;
  partieCommune?: string;
  description: string;
  categorie: Categorie;
  urgence: Urgence;
}

export interface DemandeVue {
  numero: string;
  statut: string;
  statutLibelle: string;
  canal: string;
  categorie: Categorie;
  urgence: Urgence;
  echeance: string;
  saisieLe: string;
  description: string;
  logementId: string | null;
  residenceId: string | null;
  partieCommune: string | null;
}

/** Libellés affichés : le vocabulaire du langage omniprésent, pas les codes techniques. */
export const CANAUX: readonly { valeur: Canal; libelle: string }[] = [
  { valeur: 'TELEPHONE', libelle: 'Par téléphone' },
  { valeur: 'ACCUEIL', libelle: 'À l’accueil' },
  { valeur: 'RESPONSABLE_RESIDENCE', libelle: 'Par le responsable de résidence' },
];

export const CATEGORIES: readonly { valeur: Categorie; libelle: string }[] = [
  { valeur: 'PLOMBERIE', libelle: 'Plomberie' },
  { valeur: 'CHAUFFAGE', libelle: 'Chauffage' },
  { valeur: 'ELECTRICITE', libelle: 'Électricité' },
  { valeur: 'MENUISERIE', libelle: 'Menuiserie' },
  { valeur: 'SERRURERIE', libelle: 'Serrurerie' },
  { valeur: 'ASCENSEUR', libelle: 'Ascenseur' },
  { valeur: 'PARTIES_COMMUNES', libelle: 'Parties communes' },
  { valeur: 'NUISIBLES', libelle: 'Nuisibles' },
  { valeur: 'AUTRE', libelle: 'Autre' },
];

export const URGENCES: readonly { valeur: Urgence; libelle: string; aide: string }[] = [
  {
    valeur: 'IMMEDIATE',
    libelle: 'Immédiate',
    aide: 'Danger ou perte d’usage : résolution sous 24 heures',
  },
  {
    valeur: 'URGENTE',
    libelle: 'Urgente',
    aide: 'Gêne importante sans danger : résolution sous 72 heures',
  },
  { valeur: 'NORMALE', libelle: 'Normale', aide: 'Résolution sous 15 jours ouvrés' },
];
