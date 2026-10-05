#!/bin/bash

# ==============================================================================
# 🛡️ SCRIPT DE VALIDAÇÃO AUTOMÁTICA DO DASHBOARD (FAIL-FAST)
# ==============================================================================

set -o pipefail
set -e

SCRIPT_DIR=$(dirname "$(readlink -f "$0")")
ROOT_DIR=$(dirname "$SCRIPT_DIR")
LOG_FILE="$ROOT_DIR/dashboard-validation-error.log"
DASHBOARD_DIR="$ROOT_DIR/dashboard"

# Limpa log anterior
> "$LOG_FILE"

echo "🚀 Iniciando auditoria completa do Dashboard..." | tee -a "$LOG_FILE"
echo "📂 Diretório: $DASHBOARD_DIR" | tee -a "$LOG_FILE"
echo "⏱️  Horário: $(date)" | tee -a "$LOG_FILE"
echo "--------------------------------------------------" | tee -a "$LOG_FILE"

if [ ! -d "$DASHBOARD_DIR" ]; then
    echo "❌ Erro: Diretório 'dashboard' não encontrado em $ROOT_DIR" | tee -a "$LOG_FILE"
    exit 1
fi

cd "$DASHBOARD_DIR"

# 1. Dependências
if [ ! -d "node_modules" ]; then
    echo "📥 Instalando dependências..." | tee -a "$LOG_FILE"
    if ! npm ci 2>&1 | tee -a "$LOG_FILE"; then
        echo "❌ Falha na instalação de dependências!" | tee -a "$LOG_FILE"
        exit 1
    fi
fi

# 2. Typecheck
echo "🔍 Passo 1: Verificando tipos (TypeScript)..." | tee -a "$LOG_FILE"
if ! npm run typecheck 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ FALHA NO TYPECHECK!" | tee -a "$LOG_FILE"
    exit 1
fi

# 3. Lint
echo "🧹 Passo 2: Rodando Linter..." | tee -a "$LOG_FILE"
if ! npm run lint 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ FALHA NO LINT!" | tee -a "$LOG_FILE"
    exit 1
fi

# 4. Testes Unitários
# Ignora specs E2E via jest.config.ts (testPathIgnorePatterns) — igual ao store.sh.
# O override via CLI sobrescreve o config e falha no Windows (barras invertidas).
echo "🧪 Passo 3: Executando testes unitários..." | tee -a "$LOG_FILE"
if ! npx jest --no-cache 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ TESTES FALHARAM!" | tee -a "$LOG_FILE"
    exit 1
fi

# 5. Build
echo "🏗️  Passo 4: Validando Build..." | tee -a "$LOG_FILE"
if ! npm run build 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ FALHA NO BUILD!" | tee -a "$LOG_FILE"
    exit 1
fi

echo -e "\n✅ TUDO LIMPO! Dashboard validado com sucesso." | tee -a "$LOG_FILE"
rm -f "$LOG_FILE"
exit 0

