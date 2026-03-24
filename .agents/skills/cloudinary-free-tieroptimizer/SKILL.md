# Skill: Cloudinary Free Tier Optimizer
**ID:** `skill_cloudinary_optimizer`
**Descrição:** Capacita o agente a configurar predefinições de upload (Upload Presets) restritivas na API do Cloudinary e a padronizar URLs de entrega para economizar créditos de banda, armazenamento e transformações.

## 1. Intenção: Criar ou Atualizar Upload Preset Restritivo
**Ação:** O agente realiza uma requisição autenticada para a Admin API do Cloudinary para forçar o redimensionamento de qualquer imagem no momento do upload.
* **Endpoint Alvo:** `POST /api/v1_1/<cloud_name>/upload_presets`
* **Parâmetros de Payload Exigidos:**
    * `name`: `antigravity_ecommerce_safe` (Nome do preset)
    * `unsigned`: `true` ou `false` (Dependendo do fluxo de autenticação do front-end)
    * `folder`: `produtos_ecommerce`
    * `settings`: 
        * `transformation`: `[{ width: 1200, crop: "limit" }]` (Barreira de armazenamento: impede imagens maiores que 1200px)
        * `format`: `auto`

## 2. Intenção: Padronizar e Gerar URLs Otimizadas
**Ação:** O agente intercepta o `public_id` ou a URL bruta devolvida após o upload e injeta a "Fórmula Mágica" antes de salvar o registro no banco de dados (Neon DB).
* **Regra de Construção:** Inserir `/f_auto,q_auto/` após o segmento `/upload/` da URL do Cloudinary.
* **Regras de Transformação Específicas (Prevenção de Explosão de Custos):**
    * Se o contexto for **Miniatura/Catálogo**: Injetar `c_fill,w_300,h_300,f_auto,q_auto`
    * Se o contexto for **Página de Detalhes**: Injetar `c_limit,w_800,f_auto,q_auto`
* **Saída:** String da URL final otimizada para ser persistida no banco.

## 3. Restrições e Regras de Validação do Agente
* **NUNCA** permitir que o agente salve uma URL de imagem de produto no Neon DB sem os parâmetros `f_auto` e `q_auto`.
* Ao lidar com importações em lote, o agente deve obrigatoriamente rotear todos os uploads de mídia através do preset `antigravity_ecommerce_safe` para garantir que arquivos de origens desconhecidas não estourem a cota de armazenamento.