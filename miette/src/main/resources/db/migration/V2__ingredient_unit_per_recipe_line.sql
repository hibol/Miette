-- L'unité passe de l'ingrédient (partagé entre recettes) à la ligne d'ingrédient de chaque recette.
-- La colonne ingredient.unit est conservée (plus lue par l'app) pour pouvoir revenir en arrière ;
-- elle pourra être supprimée dans une migration ultérieure.

-- Ajout de la colonne seulement si elle n'existe pas déjà : Hibernate (ddl-auto=update)
-- a pu la créer sur une base de dev avant l'introduction de Flyway.
-- (MySQL ne supporte pas ADD COLUMN IF NOT EXISTS, d'où le PREPARE.)
SET @add_unit_column = (
    SELECT IF(COUNT(*) = 0,
              'ALTER TABLE ingredient_rel_phase ADD COLUMN unit VARCHAR(255) NULL',
              'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'ingredient_rel_phase'
      AND COLUMN_NAME = 'unit'
);
PREPARE stmt FROM @add_unit_column;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Ne touche que les lignes sans unité : rejouable sans écraser une unité déjà saisie par recette.
UPDATE ingredient_rel_phase ip
JOIN ingredient i ON i.id = ip.ingredient_id
SET ip.unit = i.unit
WHERE ip.unit IS NULL;
