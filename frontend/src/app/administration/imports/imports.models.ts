/** Échanges avec l'API des imports du patrimoine (US-06, module patrimoine du back-end). */

export type StatutImport = 'REUSSI' | 'REFUSE' | 'ECHEC';

export interface AnomalieImport {
  numeroLigne: number;
  motif: string;
}

export interface RapportImport {
  id: string;
  demarreLe: string;
  fichier: string | null;
  statut: StatutImport;
  statutLibelle: string;
  lignesLues: number;
  lignesCreees: number;
  lignesMisesAJour: number;
  lignesRejetees: number;
  motif: string | null;
  anomalies: AnomalieImport[];
}
