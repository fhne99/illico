-- US-02 : le canal « ACCUEIL » devient « AGENCE », le mot employé par les gestionnaires
-- (langage omniprésent, voir docs/architecture/modelisation-ddd.md).
-- La contrainte est retirée le temps de renommer les demandes existantes, puis rétablie.

ALTER TABLE demande DROP CONSTRAINT ck_demande_canal;

UPDATE demande SET canal = 'AGENCE' WHERE canal = 'ACCUEIL';

ALTER TABLE demande ADD CONSTRAINT ck_demande_canal
    CHECK (canal IN ('APPLICATION', 'TELEPHONE', 'AGENCE', 'RESPONSABLE_RESIDENCE'));
