-- Demandes d'intervention et leurs interventions en chaîne (agrégat Demande, ADR-0007).
-- Les valeurs autorisées sont vérifiées par l'application, et de nouveau ici par défense en profondeur.

-- Séquence des numéros de demande (« 2027-000142 ») : elle ne repart pas de 1 chaque année,
-- ce qui garantit l'unicité sans dépendre de l'année ; 999 999 demandes laissent une large marge.
CREATE SEQUENCE demande_numero_seq START WITH 1 MAXVALUE 999999 NO CYCLE;

CREATE TABLE demande (
    id              UUID         PRIMARY KEY,
    version         BIGINT       NOT NULL DEFAULT 0,  -- verrou optimiste
    numero          VARCHAR(11)  NOT NULL,
    logement_id     UUID,                             -- référence au contexte Patrimoine, sans clé étrangère
    residence_id    UUID,
    partie_commune  VARCHAR(120),
    description     VARCHAR(2000) NOT NULL,
    canal           VARCHAR(30)  NOT NULL,
    saisie_le       TIMESTAMP WITH TIME ZONE NOT NULL,
    categorie       VARCHAR(30)  NOT NULL,
    urgence         VARCHAR(20)  NOT NULL,
    echeance        TIMESTAMP WITH TIME ZONE NOT NULL,
    statut          VARCHAR(20)  NOT NULL,

    CONSTRAINT uk_demande_numero UNIQUE (numero),
    CONSTRAINT ck_demande_numero_format CHECK (numero ~ '^[0-9]{4}-[0-9]{6}$'),
    -- Une demande concerne soit un logement, soit une partie commune désignée par sa résidence et son nom
    CONSTRAINT ck_demande_localisation CHECK (
        (logement_id IS NOT NULL AND residence_id IS NULL AND partie_commune IS NULL)
        OR (logement_id IS NULL AND residence_id IS NOT NULL AND partie_commune IS NOT NULL)),
    CONSTRAINT ck_demande_canal CHECK (canal IN ('APPLICATION', 'TELEPHONE', 'ACCUEIL', 'RESPONSABLE_RESIDENCE')),
    CONSTRAINT ck_demande_urgence CHECK (urgence IN ('IMMEDIATE', 'URGENTE', 'NORMALE')),
    CONSTRAINT ck_demande_statut CHECK (statut IN
        ('NOUVELLE', 'QUALIFIEE', 'PLANIFIEE', 'EN_COURS', 'TERMINEE', 'CLOSE'))
);

-- Tableau des demandes (US-19) : filtre par statut, tri par échéance
CREATE INDEX ix_demande_statut_echeance ON demande (statut, echeance);

CREATE TABLE intervention (
    id               UUID        PRIMARY KEY,
    demande_id       UUID        NOT NULL,
    ordre            INTEGER     NOT NULL,
    corps_de_metier  VARCHAR(30) NOT NULL,
    statut           VARCHAR(20) NOT NULL,
    creneau_debut    TIMESTAMP WITH TIME ZONE,
    creneau_fin      TIMESTAMP WITH TIME ZONE,
    intervenant_id   UUID,                           -- référence à un autre agrégat, sans clé étrangère pour l'instant

    CONSTRAINT fk_intervention_demande FOREIGN KEY (demande_id) REFERENCES demande (id) ON DELETE CASCADE,
    -- L'index de cette contrainte sert aussi au chargement des interventions d'une demande
    CONSTRAINT uk_intervention_ordre UNIQUE (demande_id, ordre),
    CONSTRAINT ck_intervention_ordre_positif CHECK (ordre >= 1),
    CONSTRAINT ck_intervention_statut CHECK (statut IN ('A_PLANIFIER', 'PLANIFIEE', 'EN_COURS', 'TERMINEE')),
    CONSTRAINT ck_intervention_creneau CHECK (
        (creneau_debut IS NULL AND creneau_fin IS NULL) OR (creneau_debut < creneau_fin))
);
