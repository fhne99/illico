/** Échanges avec l'API des intervenants (US-08, module prestataires du back-end). */
import { CorpsDeMetier } from '../../demandes/demandes.models';

export type TypeIntervenant = 'REGIE' | 'PRESTATAIRE';

export interface Delais {
  heuresImmediate: number;
  heuresUrgente: number;
  joursNormale: number;
}

export interface Technicien {
  id: string;
  nom: string;
  prenom: string | null;
  identifiant: string;
}

export interface Intervenant {
  id: string;
  nom: string;
  type: TypeIntervenant;
  actif: boolean;
  corpsDeMetier: CorpsDeMetier[];
  delais: Delais | null;
  techniciens: Technicien[];
}

/** Ce que l'administrateur saisit pour enregistrer ou modifier une entreprise. */
export interface SaisieIntervenant {
  nom: string;
  corpsDeMetier: CorpsDeMetier[];
  delais: Delais | null;
}

export const LIBELLES_TYPE: Readonly<Record<TypeIntervenant, string>> = {
  REGIE: 'Régie',
  PRESTATAIRE: 'Prestataire',
};

/** « 4 h, 48 h, 20 j » : immédiate, urgente, normale. */
export function delaisLisibles(delais: Delais | null): string {
  return delais
    ? `${delais.heuresImmediate} h, ${delais.heuresUrgente} h, ${delais.joursNormale} j`
    : 'Délais du bailleur';
}
