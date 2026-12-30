-- US-05 : une demande est rattachée au locataire en place au moment de sa saisie. Sans ce lien,
-- les demandes d'un ancien locataire et celles de son successeur se confondent dans le même logement :
-- on ne pourrait ni exporter « ses » demandes, ni effacer ce qui le concerne.
-- Pas de clé étrangère : les contextes Traitement des demandes et Patrimoine ne partagent que des identifiants.

ALTER TABLE demande ADD COLUMN locataire_id UUID;

-- Demandes existantes : rattachées au locataire actuellement en place, faute de mieux
UPDATE demande d
SET locataire_id = l.id
FROM locataire l
WHERE l.logement_id = d.logement_id AND l.statut = 'EN_PLACE';

CREATE INDEX ix_demande_locataire ON demande (locataire_id);
