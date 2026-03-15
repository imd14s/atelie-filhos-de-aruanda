-- Migração para corrigir o case sensitivity do ambiente do J3 Flex
-- O código Java busca por 'PRODUCTION', mas o seed inicial inseriu 'production'.

UPDATE service_provider_configs 
SET environment = 'PRODUCTION' 
WHERE environment = 'production' 
AND provider_id IN (SELECT id FROM service_providers WHERE code = 'J3_FLEX');
