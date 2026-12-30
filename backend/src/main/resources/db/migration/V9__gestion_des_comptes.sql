-- US-07 : l'administrateur crée les comptes ; chaque titulaire active le sien par un lien à usage unique.

-- Date d'activation : point de départ de l'inactivité d'un compte qui ne s'est encore jamais connecté
ALTER TABLE utilisateur ADD COLUMN active_le TIMESTAMP WITH TIME ZONE;
UPDATE utilisateur SET active_le = cree_le WHERE statut = 'ACTIF';

-- Un lien d'activation. Seule l'empreinte SHA-256 du jeton est conservée : qui lit la base
-- ne peut pas reconstituer un lien. Le secret du second facteur proposé n'est recopié sur le compte
-- qu'une fois le premier code vérifié.
CREATE TABLE jeton_activation (
    id                   UUID                     PRIMARY KEY,
    utilisateur_id       UUID                     NOT NULL REFERENCES utilisateur (id) ON DELETE CASCADE,
    empreinte            VARCHAR(64)              NOT NULL,  -- SHA-256 en hexadécimal
    secret_totp_propose  VARCHAR(64)              NOT NULL,
    cree_le              TIMESTAMP WITH TIME ZONE NOT NULL,
    expire_le            TIMESTAMP WITH TIME ZONE NOT NULL,
    utilise_le           TIMESTAMP WITH TIME ZONE,  -- rempli à l'activation : le lien ne sert qu'une fois
    annule_le            TIMESTAMP WITH TIME ZONE,  -- rempli quand un nouveau lien le remplace

    CONSTRAINT uk_jeton_activation_empreinte UNIQUE (empreinte),
    CONSTRAINT ck_jeton_activation_expiration CHECK (expire_le > cree_le)
);

CREATE INDEX ix_jeton_activation_utilisateur ON jeton_activation (utilisateur_id);
