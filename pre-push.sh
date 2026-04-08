#!/bin/bash

# A diretiva 'pipefail' garante que se o 'mvn' ou 'npm' falhar antes do '| tee', 
# o erro real seja capturado e o script não seja enganado dando falso positivo.
set -o pipefail

ROOT_DIR=$(pwd)
LOG_FILE="$ROOT_DIR/guardian-error.log"

# Limpa o arquivo de log a cada nova execução
> "$LOG_FILE"

echo "🛡️  [Pipeline Guardian] Iniciando blindagem pré-push..." | tee -a "$LOG_FILE"

# 1. Backend Validation
echo "☕ Verificando Backend (Java 21)..." | tee -a "$LOG_FILE"
cd backend || exit 1

# 1.1 Compilação
echo "  📝 Compilando Backend..." | tee -a "$LOG_FILE"
if ! mvn clean compile -DdependencyCheck.skip=true 2>&1 | tee -a "$LOG_FILE"; then
  echo -e "\n❌ Erro na Compilação do Backend! Push cancelado." | tee -a "$LOG_FILE"
  echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
  exit 1
fi

# 1.2 Testes do Backend (segundo a hierarquia: db > tests > backend)
echo "  🧪 Executando Testes do Backend..." | tee -a "$LOG_FILE"
if ! mvn test -DdependencyCheck.skip=true 2>&1 | tee -a "$LOG_FILE"; then
  echo -e "\n❌ Falha nos Testes do Backend! Push cancelado." | tee -a "$LOG_FILE"
  echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
  exit 1
fi

cd "$ROOT_DIR" || exit 1

# Função para validar módulos Node
validate_node_module() {
  local module_path=$1
  local module_name=$2
  
  echo -e "\n📦 Verificando $module_name..." | tee -a "$LOG_FILE"
  cd "$module_path" || exit 1
  
  if [ ! -d "node_modules" ]; then
    echo "📥 Instalando dependências para $module_name..." | tee -a "$LOG_FILE"
    if ! npm ci 2>&1 | tee -a "$LOG_FILE"; then
      echo -e "\n❌ Falha na instalação de dependências de $module_name. Push abortado." | tee -a "$LOG_FILE"
      exit 1
    fi
  fi

  echo "🔍 Rodando Typecheck em $module_name..." | tee -a "$LOG_FILE"
  if ! npm run typecheck 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ Falha de Typecheck em $module_name!" | tee -a "$LOG_FILE"
    echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
    exit 1
  fi
  
  echo "🧹 Rodando Lint em $module_name..." | tee -a "$LOG_FILE"
  if ! npm run lint 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ Falha de Lint em $module_name!" | tee -a "$LOG_FILE"
    echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
    exit 1
  fi

  echo "🏗️ Rodando Build em $module_name..." | tee -a "$LOG_FILE"
  if ! npm run build 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ Falha de Build em $module_name!" | tee -a "$LOG_FILE"
    echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
    exit 1
  fi
  
  cd "$ROOT_DIR" || exit 1
}

# 2. Frontend Validation
validate_node_module "frontend" "Frontend Loja"

# 3. Dashboard Admin Validation
validate_node_module "dashboard-admin" "Dashboard Admin"

echo -e "\n✅ [Pipeline Guardian] Tudo limpo! Código liberado para o push." | tee -a "$LOG_FILE"

# Apaga o log APENAS se o script chegar até aqui com sucesso total
rm -f "$LOG_FILE"

exit 0