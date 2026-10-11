#!/bin/bash

# ==============================================================================
# 🚀 INIT — Sobe backend, dashboard e store de uma vez
# ==============================================================================
# Objetivo:
#   1. Verifica se as portas estão livres. Se estiverem em uso, DERRUBA o
#      processo que as ocupa e então sobe o serviço na porta esperada.
#   2. Sobe os três serviços em background e exibe as URLs (ex.: store: ...).
#   3. Fica no aguardo. Ctrl+C encerra todos os serviços e libera as portas.
#
# Portas (sobrescrevíveis por variável de ambiente):
#   BACKEND_PORT=8000  DASHBOARD_PORT=3000  STORE_PORT=5173
#
# Timeouts de espera até a porta abrir (segundos, também configuráveis):
#   BACKEND_WAIT=240 (backend é lento: compila + Flyway + JPA)  FRONTEND_WAIT=45
# ==============================================================================

set -o pipefail

# --- Raiz do projeto ---------------------------------------------------------
SCRIPT_DIR=$(dirname "$(readlink -f "$0")")
ROOT_DIR="$SCRIPT_DIR"

# --- Portas (com default) ----------------------------------------------------
BACKEND_PORT="${BACKEND_PORT:-8000}"
DASHBOARD_PORT="${DASHBOARD_PORT:-3000}"
STORE_PORT="${STORE_PORT:-5173}"

# --- Timeouts de espera (segundos) até a porta abrir -------------------------
# O backend é lento: o mvn spring-boot:run compila e depois o Spring Boot roda
# Flyway + JPA antes de abrir a porta. Por isso o timeout é bem maior.
BACKEND_WAIT="${BACKEND_WAIT:-240}"
FRONTEND_WAIT="${FRONTEND_WAIT:-45}"

# --- Logs dos serviços -------------------------------------------------------
LOG_DIR="/tmp/atelie-init-logs"
mkdir -p "$LOG_DIR"

# --- PID dos serviços (preenchidos ao subir) ---------------------------------
BACKEND_PID=""
DASHBOARD_PID=""
STORE_PID=""

# ==============================================================================
# FUNÇÕES DE PORTA
# ==============================================================================

# Retorna os PIDs que estão escutando (LISTEN) na porta informada.
# Uso: lsof -ti tcp:<porta> -sTCP:LISTEN
pids_on_port() {
    local port="$1"
    lsof -ti tcp:"$port" -sTCP:LISTEN 2>/dev/null
}

# Retorna 0 (true) se a porta estiver em uso.
port_in_use() {
    local port="$1"
    [ -n "$(pids_on_port "$port")" ]
}

# Libera a porta: mata quem escuta nela (graceful → força) e espera liberar.
free_port() {
    local port="$1"
    local pids
    pids="$(pids_on_port "$port")"
    [ -z "$pids" ] && return 0

    echo "   ⚠️  Porta $port em uso. Encerrando processo(s): $(echo "$pids" | tr '\n' ' ')"
    # shellcheck disable=SC2086
    kill $pids 2>/dev/null

    # Espera (até 5s) a porta liberar após o kill gentil.
    local waited=0
    while port_in_use "$port" && [ "$waited" -lt 5 ]; do
        sleep 1
        waited=$((waited + 1))
    done

    # Se ainda ocupada, força (kill -9).
    if port_in_use "$port"; then
        pids="$(pids_on_port "$port")"
        echo "   💀 Forçando encerramento na porta $port: $(echo "$pids" | tr '\n' ' ')"
        # shellcheck disable=SC2086
        kill -9 $pids 2>/dev/null
        sleep 1
    fi

    echo "   ✅ Porta $port liberada."
}

# Espera a porta começar a escutar. Retorna 1 se estourar o timeout (segundos).
wait_for_port() {
    local port="$1"
    local timeout="${2:-30}"
    local waited=0
    while ! port_in_use "$port"; do
        sleep 1
        waited=$((waited + 1))
        if [ "$waited" -ge "$timeout" ]; then
            return 1
        fi
    done
    return 0
}

# ==============================================================================
# FUNÇÕES DE ARRANQUE DE CADA SERVIÇO
# ==============================================================================

# Garante npm/node no PATH (carrega nvm se o npm não estiver acessível).
ensure_node() {
    if ! command -v npm >/dev/null 2>&1; then
        export NVM_DIR="$HOME/.nvm"
        if [ -s "$NVM_DIR/nvm.sh" ]; then
            # shellcheck disable=SC1090
            . "$NVM_DIR/nvm.sh"
        else
            echo "❌ npm não encontrado. Instale o Node.js ou ajuste o PATH."
            exit 1
        fi
    fi
}

# Garante mvn no PATH (fallback para o Maven local usado em scripts/backend.sh).
ensure_maven() {
    if ! command -v mvn >/dev/null 2>&1; then
        if [ -x /tmp/apache-maven-3.9.9/bin/mvn ]; then
            export PATH="/tmp/apache-maven-3.9.9/bin:$PATH"
        else
            echo "❌ mvn não encontrado. Instale o Maven ou ajuste o PATH."
            exit 1
        fi
    fi
}

# Sobe o backend (Spring Boot) na porta BACKEND_PORT, em background.
start_backend() {
    ensure_maven
    cd "$ROOT_DIR/backend"
    # Perfil dev como default (o .env é importado pelo Spring automaticamente).
    export SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-dev}"
    nohup mvn spring-boot:run > "$LOG_DIR/backend.log" 2>&1 &
    BACKEND_PID=$!
}

# Sobe o dashboard (Vite) na porta DASHBOARD_PORT, em background.
start_dashboard() {
    ensure_node
    cd "$ROOT_DIR/dashboard"
    [ -d node_modules ] || npm ci > "$LOG_DIR/dashboard-install.log" 2>&1
    # --strictPort: falha se a porta não estiver livre (não pula para outra).
    nohup npm run dev -- --port "$DASHBOARD_PORT" --strictPort > "$LOG_DIR/dashboard.log" 2>&1 &
    DASHBOARD_PID=$!
}

# Sobe a store (Vite) na porta STORE_PORT, em background.
start_store() {
    ensure_node
    cd "$ROOT_DIR/store"
    [ -d node_modules ] || npm ci > "$LOG_DIR/store-install.log" 2>&1
    nohup npm run dev -- --port "$STORE_PORT" --strictPort > "$LOG_DIR/store.log" 2>&1 &
    STORE_PID=$!
}

# ==============================================================================
# LIMPEZA (Ctrl+C / saída) — encerra serviços e libera portas
# ==============================================================================
cleanup() {
    echo ""
    echo "🛑 Encerrando serviços..."
    [ -n "$BACKEND_PID" ] && kill "$BACKEND_PID" 2>/dev/null
    [ -n "$DASHBOARD_PID" ] && kill "$DASHBOARD_PID" 2>/dev/null
    [ -n "$STORE_PID" ] && kill "$STORE_PID" 2>/dev/null
    sleep 1
    # Garante a liberação das portas (mata processos filhos remanescentes).
    free_port "$BACKEND_PORT"
    free_port "$DASHBOARD_PORT"
    free_port "$STORE_PORT"
    echo "✅ Serviços encerrados. Até logo!"
    exit 0
}
trap cleanup INT TERM

# ==============================================================================
# PRINCIPAL
# ==============================================================================
echo "==============================================================================="
echo "🚀 Ateliê Filhos de Aruanda — Init (backend + dashboard + store)"
echo "==============================================================================="
echo "📦 Backend    → http://localhost:$BACKEND_PORT   (perfil ${SPRING_PROFILES_ACTIVE:-dev})"
echo "📊 Dashboard  → http://localhost:$DASHBOARD_PORT"
echo "🛍️  Store      → http://localhost:$STORE_PORT"
echo "📜 Logs       → $LOG_DIR"
echo "-------------------------------------------------------------------------------"

# --- 1) Libera portas ocupadas antes de subir ---------------------------------
echo "🔍 Verificando portas..."
free_port "$BACKEND_PORT"
free_port "$DASHBOARD_PORT"
free_port "$STORE_PORT"

# --- 2) Sobe os serviços -----------------------------------------------------
echo "▶️  Subindo Backend (porta $BACKEND_PORT)..."
start_backend

echo "▶️  Subindo Dashboard (porta $DASHBOARD_PORT)..."
start_dashboard

echo "▶️  Subindo Store (porta $STORE_PORT)..."
start_store

# --- 3) Aguarda cada porta abrir e reporta -----------------------------------
STATUS_BACKEND="⏳"; if wait_for_port "$BACKEND_PORT" "$BACKEND_WAIT"; then STATUS_BACKEND="✅"; else STATUS_BACKEND="❌"; fi
STATUS_DASHBOARD="⏳"; if wait_for_port "$DASHBOARD_PORT" "$FRONTEND_WAIT"; then STATUS_DASHBOARD="✅"; else STATUS_DASHBOARD="❌"; fi
STATUS_STORE="⏳"; if wait_for_port "$STORE_PORT" "$FRONTEND_WAIT"; then STATUS_STORE="✅"; else STATUS_STORE="❌"; fi

echo "-------------------------------------------------------------------------------"
echo "📊 Status:"
echo "   $STATUS_BACKEND Backend    http://localhost:$BACKEND_PORT"
echo "   $STATUS_DASHBOARD Dashboard  http://localhost:$DASHBOARD_PORT"
echo "   $STATUS_STORE Store      http://localhost:$STORE_PORT"
echo "-------------------------------------------------------------------------------"

# Se algum serviço não subiu, mostra o fim do log para diagnóstico.
if [ "$STATUS_BACKEND" = "❌" ]; then
    echo "⚠️  Backend não abriu a porta. Últimas linhas de $LOG_DIR/backend.log:"
    tail -n 20 "$LOG_DIR/backend.log" 2>/dev/null
fi
if [ "$STATUS_DASHBOARD" = "❌" ]; then
    echo "⚠️  Dashboard não abriu a porta. Últimas linhas de $LOG_DIR/dashboard.log:"
    tail -n 20 "$LOG_DIR/dashboard.log" 2>/dev/null
fi
if [ "$STATUS_STORE" = "❌" ]; then
    echo "⚠️  Store não abriu a porta. Últimas linhas de $LOG_DIR/store.log:"
    tail -n 20 "$LOG_DIR/store.log" 2>/dev/null
fi

echo "👀 Rodando. Pressione Ctrl+C para encerrar todos os serviços."
echo "==============================================================================="

# --- 4) Fica no aguardo até o Ctrl+C -----------------------------------------
wait
