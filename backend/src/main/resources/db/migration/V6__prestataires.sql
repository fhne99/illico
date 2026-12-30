-- US-08 : les intervenants (la régie du bailleur et les entreprises prestataires), leurs corps de métier,
-- leurs délais contractuels et leurs techniciens. Illico est la source de ces données.

CREATE TABLE intervenant (
    id                     UUID         PRIMARY KEY,
    nom                    VARCHAR(120) NOT NULL,
    type                   VARCHAR(12)  NOT NULL,
    actif                  BOOLEAN      NOT NULL,
    -- Délais contractuels du prestataire ; absents pour la régie, qui suit les délais du bailleur
    delai_immediate_heures INTEGER,
    delai_urgente_heures   INTEGER,
    delai_normale_jours    INTEGER,
    version                BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT ck_intervenant_type CHECK (type IN ('REGIE', 'PRESTATAIRE')),
    CONSTRAINT ck_intervenant_delais CHECK (
        type = 'REGIE'
        OR (delai_immediate_heures > 0 AND delai_urgente_heures > 0 AND delai_normale_jours > 0))
);

-- Une seule régie ; deux intervenants ne portent pas le même nom
CREATE UNIQUE INDEX uk_intervenant_regie ON intervenant (type) WHERE type = 'REGIE';
CREATE UNIQUE INDEX uk_intervenant_nom ON intervenant (lower(nom));

CREATE TABLE intervenant_corps_de_metier (
    intervenant_id  UUID        NOT NULL REFERENCES intervenant (id) ON DELETE CASCADE,
    corps_de_metier VARCHAR(20) NOT NULL,

    PRIMARY KEY (intervenant_id, corps_de_metier),
    CONSTRAINT ck_intervenant_corps_de_metier CHECK (corps_de_metier IN
        ('PLOMBIER', 'CHAUFFAGISTE', 'ELECTRICIEN', 'MENUISIER', 'SERRURIER', 'PLAQUISTE', 'PEINTRE',
         'ASCENSORISTE', 'DESINSECTISEUR', 'MULTI_SERVICES'))
);

-- Un technicien n'appartient qu'à un seul intervenant : son adresse professionnelle est unique
CREATE TABLE technicien (
    id             UUID         PRIMARY KEY,
    intervenant_id UUID         NOT NULL REFERENCES intervenant (id),
    nom            VARCHAR(80)  NOT NULL,
    prenom         VARCHAR(80),
    identifiant    VARCHAR(254) NOT NULL,

    CONSTRAINT uk_technicien_identifiant UNIQUE (identifiant)
);

CREATE INDEX ix_technicien_intervenant ON technicien (intervenant_id);

-- La régie existe d'office ; l'administrateur ajuste ensuite ses corps de métier et ses techniciens
INSERT INTO intervenant (id, nom, type, actif)
VALUES ('7a0c3c52-0d1e-4b8a-9c41-3f5d2e6b8a10', 'Régie de Logis de l''Estuaire', 'REGIE', TRUE);

INSERT INTO intervenant_corps_de_metier (intervenant_id, corps_de_metier)
VALUES ('7a0c3c52-0d1e-4b8a-9c41-3f5d2e6b8a10', 'PLOMBIER'),
       ('7a0c3c52-0d1e-4b8a-9c41-3f5d2e6b8a10', 'ELECTRICIEN'),
       ('7a0c3c52-0d1e-4b8a-9c41-3f5d2e6b8a10', 'SERRURIER'),
       ('7a0c3c52-0d1e-4b8a-9c41-3f5d2e6b8a10', 'MULTI_SERVICES');
