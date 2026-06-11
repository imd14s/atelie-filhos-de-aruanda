-- Feature v0.4.1: geração de artigo de blog por IA.
-- Reusa a MESMA linha de configuração do Vertex (credencial/projeto/região já salvos),
-- adicionando os parâmetros específicos do blog:
--   * blog_pre_prompt  — pré-prompt que orienta a escrita do título + artigo (texto/Gemini).
--   * cover_pre_prompt — pré-prompt/estilo para a geração da imagem de capa (Imagen).
--   * image_model      — modelo de geração de imagem (ex.: imagen-3.0-generate-002).

ALTER TABLE public.configuracoes_ia
    ADD COLUMN IF NOT EXISTS blog_pre_prompt text,
    ADD COLUMN IF NOT EXISTS cover_pre_prompt text,
    ADD COLUMN IF NOT EXISTS image_model character varying(128);
