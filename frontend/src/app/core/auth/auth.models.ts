export type EtapeConnexion = 'SECOND_FACTEUR_REQUIS' | 'CONNECTE' | 'REFUSEE';

/** Réponse des deux étapes de connexion de l'API. */
export interface ReponseConnexion {
  etape: EtapeConnexion;
  message: string | null;
}

/** Ce que l'application sait de l'utilisateur connecté : rien de secret. */
export interface ProfilConnecte {
  identifiant: string;
  role: string;
}

/** Libellés des rôles affichés dans l'en-tête (US-02 : locataire, gestionnaire, responsable de résidence, technicien, administrateur). */
const LIBELLES_ROLES: Readonly<Record<string, string>> = {
  LOCATAIRE: 'Locataire',
  GESTIONNAIRE: 'Gestionnaire',
  RESPONSABLE_RESIDENCE: 'Responsable de résidence',
  TECHNICIEN: 'Technicien',
  ADMINISTRATEUR: 'Administrateur',
};

export function libelleRole(role: string): string {
  return LIBELLES_ROLES[role] ?? role;
}
