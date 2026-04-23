#!/bin/bash

# A diretiva 'pipefail' garante que se o 'mvn' ou 'npm' falhar antes do '| tee',
# o erro real seja capturado e o script não seja enganado dando falso positivo.
set -o pipefail
set -e  # Exit on any error

ROOT_DIR=$(pwd)
LOG_FILE="$ROOT_DIR/guardian-error.log"
ERRORS_FOUND=0

# Limpa o arquivo de log a cada nova execução
> "$LOG_FILE"

echo "🛡️ [Pipeline Guardian] Iniciando blindagem pré-push..." | tee -a "$LOG_FILE"
echo "⚠️  Modo: ALTAMENTE RESTRITIVO - Todas as verificações devem passar" | tee -a "$LOG_FILE"

# 0. Limpeza e Conformidade de Arquivos
echo "🧹 Executando limpeza de arquivos temporários e lixo..." | tee -a "$LOG_FILE"
bash scripts/cleanup.sh | tee -a "$LOG_FILE"

# 1. Backend Validation
echo -e "\n☕ Verificando Backend (Java 21)..." | tee -a "$LOG_FILE"
cd backend || { echo "❌ Falha ao acessar diretório backend" | tee -a "$LOG_FILE"; exit 1; }

# 1.1 Compilação
echo " 📝 Compilando Backend..." | tee -a "$LOG_FILE"
if ! mvn clean compile -q 2>&1 | tee -a "$LOG_FILE"; then
  echo -e "\n❌ Erro na Compilação do Backend! Push cancelado." | tee -a "$LOG_FILE"
  echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
  exit 1
fi

# 1.2 Testes do Backend (segundo a hierarquia: db > tests > backend)
echo " 🧪 Executando Testes do Backend..." | tee -a "$LOG_FILE"
if ! mvn test 2>&1 | tee -a "$LOG_FILE"; then
  echo -e "\n❌ Falha nos Testes do Backend! Push cancelado." | tee -a "$LOG_FILE"
  echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
  exit 1
fi

# 1.3 Checkstyle (BLOQUEANTE - deve passar)
echo " 🔍 Verificando padrões de código Backend..." | tee -a "$LOG_FILE"
if ! mvn checkstyle:check -q 2>&1 | tee -a "$LOG_FILE"; then
echo -e "\n❌ Checkstyle falhou! Push cancelado." | tee -a "$LOG_FILE"
echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
exit 1
fi

cd "$ROOT_DIR" || exit 1

# Função para validar módulos Node (ALTAMENTE RESTRITIVA)
validate_node_module() {
  local module_path=$1
  local module_name=$2
  local has_errors=0

  echo -e "\n📦 Verificando $module_name..." | tee -a "$LOG_FILE"
  cd "$module_path" || { echo "❌ Falha ao acessar $module_path" | tee -a "$LOG_FILE"; exit 1; }

  # Verifica se há node_modules, se não, instala
  if [ ! -d "node_modules" ]; then
    echo "📥 Instalando dependências para $module_name..." | tee -a "$LOG_FILE"
    if ! npm ci 2>&1 | tee -a "$LOG_FILE"; then
      echo -e "\n❌ Falha na instalação de dependências de $module_name. Push abortado." | tee -a "$LOG_FILE"
      exit 1
    fi
  fi

  # 1. Typecheck (OBRIGATÓRIO - não pode ter erros de tipo)
  echo "🔍 Rodando Typecheck em $module_name (OBRIGATÓRIO)..." | tee -a "$LOG_FILE"
  if ! npm run typecheck 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ Falha de Typecheck em $module_name! Push cancelado." | tee -a "$LOG_FILE"
    echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
    exit 1
  fi

  # 2. Lint (OBRIGATÓRIO - não pode ter ERROS, warnings são permitidos)
  echo "🧹 Rodando Lint em $module_name (MODO RESTRITIVO)..." | tee -a "$LOG_FILE"
  set +e  # Não sair no erro do lint ainda
  local lint_output
  lint_output=$(npm run lint 2>&1 | tee -a "$LOG_FILE")
  local lint_exit_code=$?
  set -e
  
  # Conta erros fatais (não warnings)
  local error_count
  error_count=$(echo "$lint_output" | grep -c "✖.*error" || true)
  local warning_count
  warning_count=$(echo "$lint_output" | grep -c "warning" || true)
  
  if [ $lint_exit_code -ne 0 ]; then
    # Verifica se há erros reais (não apenas warnings)
    if echo "$lint_output" | grep -q "fatal\|Parsing error\|✖.*error"; then
      echo -e "\n❌ Falha de Lint em $module_name (${error_count} erros, ${warning_count} warnings)! Push cancelado." | tee -a "$LOG_FILE"
      echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
      exit 1
    fi
  fi
  
  echo "✅ Lint passou com ${warning_count} warnings e ${error_count} erros" | tee -a "$LOG_FILE"

  # 3. Build (OBRIGATÓRIO - deve compilar sem erros)
  echo "🏗️ Rodando Build em $module_name..." | tee -a "$LOG_FILE"
  if ! npm run build 2>&1 | tee -a "$LOG_FILE"; then
    echo -e "\n❌ Falha de Build em $module_name! Push cancelado." | tee -a "$LOG_FILE"
    echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
    exit 1
  fi

  # 4. Testes Unitários (OBRIGATÓRIO se houverem testes)
  if [ -f "package.json" ] && grep -q '"test":' package.json; then
    echo "🧪 Rodando Testes Unitários em $module_name..." | tee -a "$LOG_FILE"
    if ! npm run test 2>&1 | tee -a "$LOG_FILE"; then
      echo -e "\n❌ Falha nos Testes Unitários em $module_name! Push cancelado." | tee -a "$LOG_FILE"
      echo "Copie o conteúdo de '$LOG_FILE' e envie para a IA analisar."
      exit 1
    fi
  fi

  cd "$ROOT_DIR" || exit 1
}

# Validação adicional: Verifica se há arquivos .test.tsx ou .test.ts com erros de sintaxe
validate_test_syntax() {
  local module_path=$1
  local module_name=$2
  
  echo -e "\n🔍 Validando sintaxe de testes em $module_name..." | tee -a "$LOG_FILE"
  cd "$module_path" || { echo "❌ Falha ao acessar $module_path" | tee -a "$LOG_FILE"; exit 1; }
  
  # Verifica sintaxe TypeScript em arquivos de teste
  local test_files_with_errors=0
  if command -v npx &> /dev/null; then
    if ! npx tsc --noEmit 2>&1 | tee -a "$LOG_FILE"; then
      echo -e "\n❌ Erro de sintaxe TypeScript nos testes de $module_name!" | tee -a "$LOG_FILE"
      exit 1
    fi
  fi
  
  cd "$ROOT_DIR" || exit 1
}

# 2. Frontend Validation (ALTAMENTE RESTRITIVO)
validate_node_module "frontend" "Frontend Loja"
validate_test_syntax "frontend" "Frontend Loja"

# 3. Dashboard Admin Validation (ALTAMENTE RESTRITIVO)
validate_node_module "dashboard-admin" "Dashboard Admin"
validate_test_syntax "dashboard-admin" "Dashboard Admin"

# Verificação final: Git status
echo -e "\n🔍 Verificando status do Git..." | tee -a "$LOG_FILE"
if [ -n "$(git status --porcelain)" ]; then
  echo "⚠️  Há arquivos modificados não commitados:" | tee -a "$LOG_FILE"
  git status --short | tee -a "$LOG_FILE"
  echo -e "\n⚠️  Certifique-se de que isso é intencional." | tee -a "$LOG_FILE"
fi

echo -e "\n✅ [Pipeline Guardian] Tudo limpo! Código liberado para o push." | tee -a "$LOG_FILE"
echo "📊 Resumo: Backend ✅ | Frontend ✅ | Dashboard Admin ✅" | tee -a "$LOG_FILE"

# Apaga o log APENAS se o script chegar até aqui com sucesso total
rm -f "$LOG_FILE"

exit 0