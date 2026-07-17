#!/bin/bash

# ==============================================================================
# 🛡️ SCRIPT DE VALIDAÇÃO AUTOMÁTICA DO BACKEND (FAIL-FAST)
# ==============================================================================
# Objetivo: Rodar todos os testes do backend, parar no primeiro erro e gerar
# um relatório detalhado para correção via IA.
# ==============================================================================

set -o pipefail
set -e

SCRIPT_DIR=$(dirname "$(readlink -f "$0")")
ROOT_DIR=$(dirname "$SCRIPT_DIR")
LOG_FILE="$ROOT_DIR/backend-validation-error.log"
BACKEND_DIR="$ROOT_DIR/backend"

# Detect Java
if [ -z "$JAVA_HOME" ]; then
	JAVA_BIN=$(which java 2>/dev/null || true)
	if [ -n "$JAVA_BIN" ]; then
		JAVA_BIN=$(readlink -f "$JAVA_BIN" 2>/dev/null || echo "$JAVA_BIN")
		export JAVA_HOME=$(dirname "$(dirname "$JAVA_BIN")")
	else
		echo "❌ JAVA_HOME não definido e java não encontrado no PATH."
		exit 1
	fi
fi
export PATH=$JAVA_HOME/bin:/tmp/apache-maven-3.9.9/bin:$PATH

# Limpa log anterior
> "$LOG_FILE"

echo "🚀 Iniciando auditoria completa do Backend..." | tee -a "$LOG_FILE"
echo "📂 Diretório: $BACKEND_DIR" | tee -a "$LOG_FILE"
echo "⏱️  Horário: $(date)" | tee -a "$LOG_FILE"
echo "--------------------------------------------------" | tee -a "$LOG_FILE"

if [ ! -d "$BACKEND_DIR" ]; then
    echo "❌ Erro: Diretório 'backend' não encontrado em $ROOT_DIR" | tee -a "$LOG_FILE"
    exit 1
fi

cd "$BACKEND_DIR"

# 1. Compilação Limpa
echo "🛠️  Passo 1: Compilando e verificando sintaxe..." | tee -a "$LOG_FILE"
if ! mvn clean compile -q 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ FALHA NA COMPILAÇÃO! Interrompendo..." | tee -a "$LOG_FILE"
    echo "Aguarde... gerando relatório de erro para a IA."
    exit 1
fi

# 2. Execução de Testes com Fail-Fast
echo "🧪 Passo 2: Executando suíte de testes (MODO FAIL-FAST)..." | tee -a "$LOG_FILE"
# -ff (fail-fast): para no primeiro erro
# -Dspring.profiles.active=test: garante perfil de teste
if ! mvn test -ff -Dspring.profiles.active=test 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ TESTES FALHARAM! O primeiro erro encontrado foi registrado." | tee -a "$LOG_FILE"
    echo "--------------------------------------------------" | tee -a "$LOG_FILE"
    echo "📄 RELATÓRIO GERADO: $LOG_FILE"
    echo "👉 Instrução para IA: 'Analise o arquivo $LOG_FILE e aplique as correções necessárias nos testes/código.'"
    exit 1
fi

# 3. Verificações Estáticas (Opcional, mas recomendado)
echo "🔍 Passo 3: Verificando Checkstyle e PMD..." | tee -a "$LOG_FILE"
if ! mvn checkstyle:check pmd:check -q 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n⚠️  Violações de padrões encontradas!" | tee -a "$LOG_FILE"
    exit 1
fi

echo -e "\n✅ TUDO LIMPO! Backend validado com sucesso." | tee -a "$LOG_FILE"
echo "📊 Todos os testes passaram e as regras de arquitetura foram respeitadas."

# Remove o log de erro se tudo passou
rm -f "$LOG_FILE"

exit 0
