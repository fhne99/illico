/** US-04 : une ligne du journal d'audit, telle que l'API la renvoie. */
export interface EntreeAudit {
  survenueLe: string;
  auteur: string;
  auteurRole: string | null;
  action: string;
  actionLibelle: string;
  objetType: string;
  objetReference: string;
}

export interface PageJournalAudit {
  entrees: EntreeAudit[];
  page: number;
  nombreDePages: number;
  nombreDEntrees: number;
}

/** Critères de recherche ; un critère vide n'est pas envoyé. */
export interface FiltresAudit {
  du?: string;
  au?: string;
  auteur?: string;
  /** Numéro de demande ou adresse d'un compte. */
  objet?: string;
}
