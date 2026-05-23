-- V62__rename_inventory_movements_type_to_movement_type.sql
-- Alinha o schema com a entidade InventoryMovementEntity, que mapeia
-- @Column(name = "movement_type", nullable = false).
--
-- A coluna `type` foi criada em V1 (e expandida para VARCHAR(100) em V2).
-- Um refactor posterior renomeou o field Java para `movementType` mas a
-- coluna do BD ficou desalinhada. ddl-auto=update criou a coluna fantasma
-- `movement_type` em dev, mas em prod com `validate` a inicialização
-- falha — e qualquer INSERT via JPA falha porque a coluna `type`
-- (NOT NULL) fica vazia.

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'inventory_movements' AND column_name = 'movement_type'
    ) THEN
        ALTER TABLE inventory_movements ADD COLUMN movement_type VARCHAR(100);
    END IF;
END $$;

UPDATE inventory_movements
SET movement_type = COALESCE(movement_type, type)
WHERE movement_type IS NULL;

ALTER TABLE inventory_movements ALTER COLUMN movement_type SET NOT NULL;

ALTER TABLE inventory_movements DROP COLUMN IF EXISTS type;
