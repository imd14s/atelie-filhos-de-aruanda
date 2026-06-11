-- Fix: a config de IA podia ter linhas duplicadas por nome (ex.: 2x "Gemini"),
-- pois o saveConfig inseria uma nova linha a cada "Salvar" (a tela não envia id).
-- Isso fazia findByNomeIaIgnoreCase estourar (NonUniqueResult) → 500 em TODA
-- geração por IA (produto e blog).

-- 1) Deduplica mantendo a linha mais recente por nome (case-insensitive). A mais
--    nova carrega os campos completos (pré-prompts, modelo de imagem) e o Service
--    Account; o desempate por id garante determinismo quando updated_at coincide.
DELETE FROM public.configuracoes_ia a
USING public.configuracoes_ia b
WHERE lower(a.nome_ia) = lower(b.nome_ia)
  AND (
        COALESCE(a.updated_at, a.created_at) < COALESCE(b.updated_at, b.created_at)
        OR (COALESCE(a.updated_at, a.created_at) = COALESCE(b.updated_at, b.created_at) AND a.id < b.id)
      );

-- 2) Impede recorrência: nome único (case-insensitive, alinhado ao lookup IgnoreCase).
CREATE UNIQUE INDEX IF NOT EXISTS uq_configuracoes_ia_nome_ia_lower
    ON public.configuracoes_ia (lower(nome_ia));
