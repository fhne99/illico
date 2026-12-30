-- US-04 : journal d'audit des accès aux données personnelles, pour le DPO.
-- Qui (auteur), quand, quoi (action), sur quel objet. Pas de clé étrangère vers les comptes :
-- la trace doit survivre à la suppression du compte de son auteur (même choix que ADR-0005).

CREATE TABLE entree_audit (
    id                  UUID                     PRIMARY KEY,
    survenue_le         TIMESTAMP WITH TIME ZONE NOT NULL,
    auteur_id           UUID,                    -- vide pour une action du système (tâche planifiée)
    auteur_identifiant  VARCHAR(254)             NOT NULL,
    auteur_role         VARCHAR(30),
    action              VARCHAR(40)              NOT NULL,
    objet_type          VARCHAR(30)              NOT NULL,
    objet_reference     VARCHAR(60)              NOT NULL
);

CREATE INDEX ix_entree_audit_date ON entree_audit (survenue_le);
CREATE INDEX ix_entree_audit_objet ON entree_audit (objet_type, objet_reference);

-- Le journal ne peut pas être modifié depuis l'application, ni par un bogue, ni par une injection SQL :
-- la base refuse toute modification, et toute suppression d'une entrée de moins de six mois,
-- durée minimale de conservation recommandée par la CNIL (délibération n° 2021-122). Seule la purge
-- des entrées expirées (ADR-0008) peut donc supprimer quelque chose.
CREATE FUNCTION entree_audit_protegee() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'UPDATE' THEN
        RAISE EXCEPTION 'Le journal d''audit ne peut pas être modifié';
    END IF;
    IF TG_OP = 'TRUNCATE' THEN
        RAISE EXCEPTION 'Le journal d''audit ne peut pas être vidé';
    END IF;
    IF OLD.survenue_le > now() - INTERVAL '6 months' THEN
        RAISE EXCEPTION 'Une entrée du journal d''audit de moins de six mois ne peut pas être supprimée';
    END IF;
    RETURN OLD;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_entree_audit_protegee
    BEFORE UPDATE OR DELETE ON entree_audit
    FOR EACH ROW EXECUTE FUNCTION entree_audit_protegee();

CREATE TRIGGER tg_entree_audit_non_videe
    BEFORE TRUNCATE ON entree_audit
    FOR EACH STATEMENT EXECUTE FUNCTION entree_audit_protegee();
