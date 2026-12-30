import { Intervenant } from './prestataires.models';

/** Données de test partagées par les tests des écrans des prestataires. */
export const REGIE: Intervenant = {
  id: 'regie',
  nom: 'Régie de Logis de l’Estuaire',
  type: 'REGIE',
  actif: true,
  corpsDeMetier: ['ELECTRICIEN', 'PLOMBIER'],
  delais: null,
  techniciens: [
    { id: 't1', nom: 'Benali', prenom: 'Karim', identifiant: 'karim.benali@logis-estuaire.fr' },
  ],
};

export const PLATRERIE: Intervenant = {
  id: 'platrerie',
  nom: 'Plâtrerie Morel',
  type: 'PRESTATAIRE',
  actif: true,
  corpsDeMetier: ['PEINTRE', 'PLAQUISTE'],
  delais: { heuresImmediate: 4, heuresUrgente: 48, joursNormale: 20 },
  techniciens: [],
};
