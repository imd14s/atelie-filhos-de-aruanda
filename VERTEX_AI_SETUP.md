# Setup Vertex AI — comandos para o Google Cloud Shell

Projeto: **n8nautomacao-484220** · Service Account: **aruanda-vertex** · Região sugerida: **us-central1**

> Por que deu erro antes: a variável `$PROJECT_ID` estava vazia e havia o typo `role/`
> (o certo é `roles/`). Os comandos abaixo usam **valores fixos** (sem variáveis) e já
> estão corrigidos — é só copiar e colar um de cada vez, na ordem.

---

## 1) Definir o projeto

```bash
gcloud config set project n8nautomacao-484220
```

## 2) Criar a Service Account

```bash
gcloud iam service-accounts create aruanda-vertex \
  --display-name="Atelie Aruanda - Vertex AI" \
  --project=n8nautomacao-484220
```

> Se aparecer **"already exists"**, tudo bem — significa que ela já foi criada antes.
> Pode seguir para o passo 3.

## 3) Conceder o papel "Usuário da Vertex AI"

```bash
gcloud projects add-iam-policy-binding n8nautomacao-484220 \
  --member="serviceAccount:aruanda-vertex@n8nautomacao-484220.iam.gserviceaccount.com" \
  --role="roles/aiplatform.user"
```

## 4) Gerar a chave JSON

```bash
gcloud iam service-accounts keys create aruanda-vertex-key.json \
  --iam-account=aruanda-vertex@n8nautomacao-484220.iam.gserviceaccount.com
```

## 5) Mostrar o JSON para copiar

```bash
cat aruanda-vertex-key.json
```

Copie **todo** o conteúdo impresso (começa com `{ "type": "service_account", ... }`).

---

## 6) Colar no dashboard

Em **Configurações → Inteligência Artificial**:

| Campo | Valor |
|---|---|
| Provedor | Google Vertex AI |
| Projeto (GCP) | `n8nautomacao-484220` |
| Região | `us-central1` |
| Modelo | `gemini-1.5-flash-002` (ou `gemini-2.5-flash`) |
| Service Account (JSON) | cole o JSON do passo 5 |

Salvar → deve aparecer **"configurado ✔"**.

## 7) Apagar a chave do Cloud Shell (segurança)

Depois de colar no dashboard:

```bash
rm aruanda-vertex-key.json
```

---

## Se o passo 4 (gerar chave) falhar

Algumas organizações bloqueiam chaves de Service Account por política
(`iam.disableServiceAccountKeyCreation`). Se aparecer um erro de "key creation is
disabled", me avise — nesse caso usamos outra abordagem (Workload Identity ou liberar a
política temporariamente).
