#!/bin/bash

# ==============================================================================
# 🛡️ PIPELINE GUARDIAN (PRE-PUSH)
# ==============================================================================
# Este script centraliza a validação de todos os módulos do projeto.
# Ele delega a responsabilidade para scripts especializados em ./scripts/
# ==============================================================================

set -o pipefail
set -e

SCRIPT_DIR=$(dirname "$(readlink -f "$0")")
ROOT_DIR=$(dirname "$SCRIPT_DIR")
LOG_FILE="$ROOT_DIR/guardian-error.log"

# Limpa o arquivo de log a cada nova execução
> "$LOG_FILE"

echo "🛡️ [Pipeline Guardian] Iniciando blindagem pré-push..." | tee -a "$LOG_FILE"
echo "⚠️  Modo: ALTAMENTE RESTRITIVO - Todas as verificações devem passar" | tee -a "$LOG_FILE"
echo "--------------------------------------------------" | tee -a "$LOG_FILE"

# 0. Limpeza
echo "🧹 Passo 0: Limpando arquivos temporários..." | tee -a "$LOG_FILE"
bash "$SCRIPT_DIR/cleanup.sh" | tee -a "$LOG_FILE"

# 1. Backend Validation
echo -e "\n☕ Passo 1: Validando Backend (Java)..." | tee -a "$LOG_FILE"
if ! bash "$SCRIPT_DIR/backend.sh"; then
    echo "❌ Falha crítica no Backend! Abortando push." | tee -a "$LOG_FILE"
    exit 1
fi

# 2. Store Validation
echo -e "\n🛍️  Passo 2: Validando Store..." | tee -a "$LOG_FILE"
if ! bash "$SCRIPT_DIR/store.sh"; then
    echo "❌ Falha crítica na Store! Abortando push." | tee -a "$LOG_FILE"
    exit 1
fi

# 3. Dashboard Validation
echo -e "\n📊 Passo 3: Validando Dashboard..." | tee -a "$LOG_FILE"
if ! bash "$SCRIPT_DIR/dashboard.sh"; then
    echo "❌ Falha crítica no Dashboard! Abortando push." | tee -a "$LOG_FILE"
    exit 1
fi

# 4. Verificação final: Git status
echo -e "\n🔍 Passo 4: Verificando integridade do repositório..." | tee -a "$LOG_FILE"
if [ -n "$(git status --porcelain)" ]; then
    echo "⚠️  Aviso: Há arquivos modificados não commitados." | tee -a "$LOG_FILE"
    git status --short | tee -a "$LOG_FILE"
fi

echo -e "\n✅ [Pipeline Guardian] Tudo limpo! Código liberado para o push." | tee -a "$LOG_FILE"
echo "📊 Resumo: Backend ✅ | Store ✅ | Dashboard ✅" | tee -a "$LOG_FILE"

# Apaga o log de erro geral se tudo passou
rm -f "$LOG_FILE"

exit 0