/** US-07 : un compte, tel que l'API le présente à l'administrateur. */
export interface Compte {
  id: string;
  identifiant: string;
  role: string;
  roleLibelle: string;
  codeResidence: string | null;
  statut: 'EN_ATTENTE_ACTIVATION' | 'ACTIF' | 'DESACTIVE';
  derniereConnexion: string | null;
  joursSansConnexion: number | null;
  aSignaler: boolean;
}

export interface ResultatEnvoi {
  compte: Compte;
  lienEnvoye: boolean;
}

/** Les rôles que l'administrateur attribue ; les locataires activent leur compte avec un code (US-09). */
export const ROLES_ATTRIBUABLES = [
  { code: 'GESTIONNAIRE', libelle: 'Gestionnaire' },
  { code: 'RESPONSABLE_RESIDENCE', libelle: 'Responsable de résidence' },
  { code: 'TECHNICIEN', libelle: 'Technicien' },
  { code: 'ADMINISTRATEUR', libelle: 'Administrateur' },
] as const;

export const LIBELLES_STATUT: Record<Compte['statut'], string> = {
  EN_ATTENTE_ACTIVATION: 'En attente d’activation',
  ACTIF: 'Actif',
  DESACTIVE: 'Désactivé',
};
