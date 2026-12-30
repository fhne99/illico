/** US-05 : ce qu'Illico sait d'un locataire. */
export interface FicheLocataire {
  id: string;
  code: string;
  civilite: string | null;
  nom: string;
  prenom: string | null;
  telephone: string | null;
  email: string | null;
  enPlace: boolean;
  logement: {
    code: string;
    residence: string;
    adresse: string;
    batiment: string | null;
    etage: string | null;
    porte: string | null;
  } | null;
}

/** Une fiche, et ce qu'un effacement toucherait. */
export interface Situation {
  locataire: FicheLocataire;
  nombreDeDemandes: number;
  aUnCompte: boolean;
}

export interface Effacement {
  code: string;
  demandesAnonymisees: number;
  compteSupprime: boolean;
}

export function nomComplet(fiche: FicheLocataire): string {
  return [fiche.civilite, fiche.prenom, fiche.nom].filter((partie) => !!partie).join(' ');
}
