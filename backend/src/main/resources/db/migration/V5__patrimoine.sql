-- US-06 : le patrimoine du bailleur (résidences, logements, locataires), importé chaque nuit
-- du logiciel de gestion locative, et les rapports d'import.
-- Le logiciel de gestion locative reste la source : chaque ligne porte le code qu'il lui a attribué.

CREATE TABLE residence (
    id          UUID         PRIMARY KEY,
    code        VARCHAR(20)  NOT NULL,
    nom         VARCHAR(120) NOT NULL,
    adresse     VARCHAR(200) NOT NULL,
    code_postal VARCHAR(5)   NOT NULL,
    ville       VARCHAR(80)  NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT uk_residence_code UNIQUE (code),
    CONSTRAINT ck_residence_code_postal CHECK (code_postal ~ '^[0-9]{5}$')
);

CREATE TABLE logement (
    id           UUID        PRIMARY KEY,
    code         VARCHAR(20) NOT NULL,
    residence_id UUID        NOT NULL REFERENCES residence (id),
    batiment     VARCHAR(20),
    etage        VARCHAR(10),
    porte        VARCHAR(20),
    type         VARCHAR(2)  NOT NULL,
    version      BIGINT      NOT NULL DEFAULT 0,

    CONSTRAINT uk_logement_code UNIQUE (code),
    CONSTRAINT ck_logement_type CHECK (type IN ('T1', 'T2', 'T3', 'T4', 'T5', 'T6'))
);

CREATE INDEX ix_logement_residence ON logement (residence_id);

-- Minimisation (RGPD) : seulement de quoi joindre le locataire
CREATE TABLE locataire (
    id          UUID         PRIMARY KEY,
    code        VARCHAR(20)  NOT NULL,
    civilite    VARCHAR(10),
    nom         VARCHAR(80)  NOT NULL,
    prenom      VARCHAR(80),
    telephone   VARCHAR(20),
    email       VARCHAR(254),
    logement_id UUID         REFERENCES logement (id),
    statut      VARCHAR(10)  NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT uk_locataire_code UNIQUE (code),
    CONSTRAINT ck_locataire_statut CHECK (statut IN ('EN_PLACE', 'PARTI')),
    CONSTRAINT ck_locataire_en_place_loge CHECK (statut = 'PARTI' OR logement_id IS NOT NULL)
);

-- Un logement n'a qu'un titulaire du bail en place
CREATE UNIQUE INDEX uk_locataire_titulaire_en_place ON locataire (logement_id) WHERE statut = 'EN_PLACE';

CREATE TABLE rapport_import (
    id                  UUID                     PRIMARY KEY,
    demarre_le          TIMESTAMP WITH TIME ZONE NOT NULL,
    termine_le          TIMESTAMP WITH TIME ZONE NOT NULL,
    fichier             VARCHAR(200),
    statut              VARCHAR(10)              NOT NULL,
    lignes_lues         INTEGER                  NOT NULL,
    lignes_creees       INTEGER                  NOT NULL,
    lignes_mises_a_jour INTEGER                  NOT NULL,
    lignes_rejetees     INTEGER                  NOT NULL,
    motif               VARCHAR(300),

    CONSTRAINT ck_rapport_import_statut CHECK (statut IN ('REUSSI', 'REFUSE', 'ECHEC'))
);

-- Historique des imports, du plus récent au plus ancien
CREATE INDEX ix_rapport_import_demarre_le ON rapport_import (demarre_le DESC);

-- Le motif nomme la colonne en cause, jamais sa valeur : aucune donnée personnelle n'est recopiée ici
CREATE TABLE anomalie_import (
    rapport_id   UUID         NOT NULL REFERENCES rapport_import (id) ON DELETE CASCADE,
    numero_ligne INTEGER      NOT NULL,
    motif        VARCHAR(300) NOT NULL
);

CREATE INDEX ix_anomalie_import_rapport ON anomalie_import (rapport_id);
