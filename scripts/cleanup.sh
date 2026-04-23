#!/bin/bash

# Script de Limpeza e Conformidade - Ateliê Filhos de Aruanda

ROOT_DIR=$(pwd)

echo "🧹 Iniciando limpeza de arquivos temporários e diretórios vazios..."

# 1. Remover arquivos de log
echo "📄 Removendo arquivos .log..."
find . -name "*.log" -type f -delete

# 2. Remover imagens de debug e prints temporários
# APENAS arquivos que começam com debug- para evitar apagar mídias legítimas
echo "🖼️  Removendo imagens de debug (debug-*.png)..."
find . -name "debug-*.png" -type f -not -path "*/uploads/*" -delete

# 3. Remover outros arquivos temporários conhecidos
echo "🗑️  Removendo arquivos temporários de teste e build..."
find . -name "test_output.txt" -type f -delete
find . -name ".DS_Store" -type f -delete
find . -name "Thumbs.db" -type f -delete

# 4. Remover diretórios vazios
# Regra: Ignora diretórios ocultos, node_modules e DIRETÓRIOS DE UPLOAD/MÍDIA
# Protege diretórios que possuem .gitkeep
echo "📂 Removendo diretórios vazios (exceto protegidos ou mídias)..."
find . -type d \
    -not -path "*/.*" \
    -not -path "*/node_modules*" \
    -not -path "*/uploads*" \
    -not -path "*/media*" \
    -empty \
    -delete

echo "✅ Limpeza concluída com sucesso!"
