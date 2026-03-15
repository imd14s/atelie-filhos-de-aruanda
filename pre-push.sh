#!/bin/bash

# Pipeline Guardian - Pre-push Hook
# Este script sincroniza as validações locais com o GitHub Actions.

echo "🛡️  [Pipeline Guardian] Iniciando blindagem pré-push..."

# 1. Backend Validation
echo "☕ Verificando Backend (Compilação e Testes)..."
cd backend
if ! mvn clean test -DdependencyCheck.skip=true; then
  echo "❌ Erro no Backend! Build cancelado."
  exit 1
fi
cd ..

# Função para validar módulos Node
validate_node_module() {
  local module_path=$1
  local module_name=$2
  
  echo "📦 Verificando $module_name..."
  cd "$module_path"
  
  # Garantir dependências limpas
  if [ ! -d "node_modules" ]; then
    echo "📥 Instalando dependências para $module_name..."
    npm ci || { echo "❌ Falha na instalação de dependências de $module_name"; exit 1; }
  fi

  echo "🔍 Rodando Typecheck, Lint e Testes em $module_name..."
  if ! (npm run typecheck && npm run lint && npm run test); then
    echo "❌ Falha técnica em $module_name! Push abortado."
    exit 1
  fi
  
  cd ..
}

# 2. Frontend Validation
validate_node_module "frontend" "Frontend Loja"

# 3. Dashboard Admin Validation
validate_node_module "dashboard-admin" "Dashboard Admin"

echo "✅ [Pipeline Guardian] Tudo limpo! Enviando código para o servidor..."
exit 0