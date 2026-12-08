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
export type CorpsDeMetier =
  | 'PLOMBIER'
  | 'CHAUFFAGISTE'
  | 'ELECTRICIEN'
  | 'MENUISIER'
  | 'SERRURIER'
  | 'PLAQUISTE'
  | 'PEINTRE'
  | 'ASCENSORISTE'
  | 'DESINSECTISEUR'
  | 'MULTI_SERVICES';
export type StatutIntervention = 'A_PLANIFIER' | 'PLANIFIEE' | 'EN_COURS' | 'TERMINEE';

/** Actions du cycle de vie : c'est l'API (le domaine) qui dit lesquelles sont possibles. */
export type ActionDemande =
  | 'QUALIFIER'
  | 'AJOUTER_INTERVENTION'
  | 'PLANIFIER'
  | 'DEMARRER'
  | 'TERMINER'
  | 'SIGNALER_ABSENCE'
  | 'CLOTURER';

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

export interface InterventionVue {
  ordre: number;
  corpsDeMetier: CorpsDeMetier;
  statut: StatutIntervention;
  creneauDebut: string | null;
  creneauFin: string | null;
  intervenantId: string | null;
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
  interventions: InterventionVue[];
  actionsPossibles: ActionDemande[];
}

export interface Planification {
  debut: string;
  fin: string;
  intervenantId: string;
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

export const URGENCES: readonly {
  valeur: Urgence;
  libelle: string;
  aide: string;
  delai: string;
}[] = [
  {
    valeur: 'IMMEDIATE',
    libelle: 'Immédiate',
    aide: 'Danger ou perte d’usage : résolution sous 24 heures',
    delai: 'sous 24 heures',
  },
  {
    valeur: 'URGENTE',
    libelle: 'Urgente',
    aide: 'Gêne importante sans danger : résolution sous 72 heures',
    delai: 'sous 72 heures',
  },
  {
    valeur: 'NORMALE',
    libelle: 'Normale',
    aide: 'Résolution sous 15 jours ouvrés',
    delai: 'sous 15 jours ouvrés',
  },
];

export const CORPS_DE_METIER: readonly { valeur: CorpsDeMetier; libelle: string }[] = [
  { valeur: 'PLOMBIER', libelle: 'Plombier' },
  { valeur: 'CHAUFFAGISTE', libelle: 'Chauffagiste' },
  { valeur: 'ELECTRICIEN', libelle: 'Électricien' },
  { valeur: 'MENUISIER', libelle: 'Menuisier' },
  { valeur: 'SERRURIER', libelle: 'Serrurier' },
  { valeur: 'PLAQUISTE', libelle: 'Plaquiste' },
  { valeur: 'PEINTRE', libelle: 'Peintre' },
  { valeur: 'ASCENSORISTE', libelle: 'Ascensoriste' },
  { valeur: 'DESINSECTISEUR', libelle: 'Désinsectiseur' },
  { valeur: 'MULTI_SERVICES', libelle: 'Multi-services' },
];

export const STATUTS_INTERVENTION: Readonly<Record<StatutIntervention, string>> = {
  A_PLANIFIER: 'À planifier',
  PLANIFIEE: 'Planifiée',
  EN_COURS: 'En cours',
  TERMINEE: 'Terminée',
};

/** Retrouve le libellé d'une valeur dans une des listes ci-dessus. */
export function libelleDe<T extends string>(
  liste: readonly { valeur: T; libelle: string }[],
  valeur: T,
): string {
  return liste.find((element) => element.valeur === valeur)?.libelle ?? valeur;
}
