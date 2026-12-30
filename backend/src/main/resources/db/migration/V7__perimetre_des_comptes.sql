-- US-03 : un responsable de résidence ne voit que sa résidence. Elle est désignée par son code dans le
-- logiciel de gestion locative, stable d'un import à l'autre ; le compte peut donc être rattaché
-- avant même le premier import du patrimoine.

ALTER TABLE utilisateur ADD COLUMN code_residence VARCHAR(20);

ALTER TABLE utilisateur ADD CONSTRAINT ck_utilisateur_code_residence
    CHECK (code_residence IS NULL OR role = 'RESPONSABLE_RESIDENCE');
