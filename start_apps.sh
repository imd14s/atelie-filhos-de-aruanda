#!/bin/bash
set -euo pipefail

# ========================================
# Ateliê Filhos de Aruanda — Dev Startup
# ========================================

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
LOG_DIR="$ROOT_DIR/.dev-logs"
REPORT="$ROOT_DIR/terminal_erro.md"

BACKEND_LOG="$LOG_DIR/backend.log"
DASHBOARD_LOG="$LOG_DIR/dashboard.log"
STORE_LOG="$LOG_DIR/store.log"

# Portas definidas
PORT_BACKEND=8000
PORT_DASHBOARD=3000
PORT_STORE=5173

BACKEND_WAIT=90
DB_WAIT=15

# Cores
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
NC='\033[0m'

log() { echo -e "${CYAN}[$1]${NC} $2"; }
ok() { echo -e "${GREEN} ✅ $1${NC}"; }
warn() { echo -e "${YELLOW} ⚠️ $1${NC}"; }
fail() { echo -e "${RED} ❌ $1${NC}"; }

# 0. Preparar diretório de logs
mkdir -p "$LOG_DIR"
: > "$BACKEND_LOG"
: > "$DASHBOARD_LOG"
: > "$STORE_LOG"

# 1. Limpeza de portas
kill_port() {
    local port=$1
    local pids
    pids=$(lsof -ti:"$port" 2>/dev/null || true)
    if [ -n "$pids" ]; then
        echo "$pids" | xargs kill -9 2>/dev/null || true
        warn "Porta $port liberada (PID: $pids)"
    fi
}

log "LIMPEZA" "Liberando portas..."
kill_port $PORT_BACKEND
kill_port $PORT_DASHBOARD
kill_port $PORT_STORE
kill_port 5432  # PostgreSQL

# 2. Definir variáveis padrão (sem依赖 de arquivo .env na raiz)
log "ENV" "Definindo variáveis de ambiente..."

DB_USER=${DB_USER:-atelie_user}
DB_PASSWORD=${DB_PASSWORD:-***REMOVED***}
DB_NAME=${DB_NAME:-atelie_db}
DB_PORT=${DB_PORT:-5432}
SERVER_PORT=${SERVER_PORT:-8000}
TZ=${TZ:-America/Sao_Paulo}

ok "Variáveis definidas (DB: $DB_USER@$DB_NAME)"

# 3. Docker DB (PostgreSQL)
log "DOCKER" "Subindo PostgreSQL na porta 5432..."

# Garantir que Docker Compose está disponível
if ! command -v docker &> /dev/null; then
    fail "Docker não está instalado"
    exit 1
fi

# Remover container antigo se existir
docker rm -f atelie_db 2>/dev/null || true

# Iniciar apenas o serviço db
docker compose -f "$ROOT_DIR/docker-compose.yml" up -d db

log "DOCKER" "Aguardando PostgreSQL ficar healthy (${DB_WAIT}s)..."
sleep 3

# Verificar se o banco está pronto
for i in $(seq 1 "$DB_WAIT"); do
    if docker exec atelie_db pg_isready -U "${DB_USER:-atelie_user}" -d "${DB_NAME:-atelie_db}" &>/dev/null; then
        ok "PostgreSQL pronto na porta 5432"
        break
    fi
    if [ $i -eq "$DB_WAIT" ]; then
        warn "PostgreSQL pode não estar totalmente pronto"
    fi
    sleep 1
done

# 4. Backend (Spring Boot)
log "BACKEND" "Compilando e iniciando na porta $PORT_BACKEND..."

# Criar .env local para o backend se não existir
if [ ! -f "$ROOT_DIR/backend/.env.local" ]; then
    cat > "$ROOT_DIR/backend/.env.local" << EOF
DB_HOST=localhost
DB_PORT=5432
DB_NAME=${DB_NAME:-atelie_db}
DB_USER=${DB_USER:-atelie_user}
DB_PASSWORD=${DB_PASSWORD:-***REMOVED***}
SERVER_PORT=$PORT_BACKEND
JWT_SECRET=${JWT_SECRET:-MySuperSecretKeyForDevEnvironment_MustBeLongAndBase64SecureKey123456789}
JWT_EXPIRATION_MS=86400000
GOOGLE_CLIENT_ID=***REMOVED***
ENCRYPTION_KEY=***REMOVED***
ENCRYPTION_SALT=5c0744940b5c369b
ADMIN_EMAIL=admin@atelie.com
ADMIN_PASSWORD=***REMOVED***
MAX_UPLOAD_MB=50
MAIL_HOST=gmail.smtp.com
MAIL_PORT=587
MERCADOPAGO_MODE=sandbox
LOG_LEVEL=INFO
EOF
fi

(cd "$ROOT_DIR/backend" && \
    set -a && source .env.local && set +a && \
    SERVER_PORT=$PORT_BACKEND \
    DB_HOST=localhost \
    DB_PORT=5432 \
    DB_NAME=${DB_NAME:-atelie_db} \
    DB_USER=${DB_USER:-atelie_user} \
    DB_PASSWORD=${DB_PASSWORD:-***REMOVED***} \
    mvn clean spring-boot:run -DskipTests -Dmaven.test.skip=true 2>&1) > "$BACKEND_LOG" 2>&1 &
BACKEND_PID=$!

# 5. Dashboard Admin (React)
log "DASHBOARD" "Iniciando na porta $PORT_DASHBOARD..."

# Verificar se precisa instalar dependências
if [ ! -d "$ROOT_DIR/dashboard-admin/node_modules" ]; then
	log "DASHBOARD" "Instalando dependências..."
	cd "$ROOT_DIR/dashboard-admin" && npm install
fi

# Usar .env existente (VITE_API_URL deve ser http://localhost:8000 sem /api)
(cd "$ROOT_DIR/dashboard-admin" && \
	npm run dev -- --port $PORT_DASHBOARD) > "$DASHBOARD_LOG" 2>&1 &
DASHBOARD_PID=$!

# 6. Store (Frontend - Loja)
log "STORE" "Iniciando na porta $PORT_STORE..."

# Verificar se precisa instalar dependências
if [ ! -d "$ROOT_DIR/frontend/node_modules" ]; then
	log "STORE" "Instalando dependências..."
	cd "$ROOT_DIR/frontend" && npm install
fi

# Usar .env existente (VITE_API_URL deve ser http://localhost:8000 sem /api)
(cd "$ROOT_DIR/frontend" && \
	npm run dev -- --port $PORT_STORE) > "$STORE_LOG" 2>&1 &
STORE_PID=$!

# 7. Aguardar e validar serviços
log "VALIDAÇÃO" "Aguardando serviços iniciarem..."

# Validar Backend
BACKEND_STARTED=false
for i in $(seq 1 "$BACKEND_WAIT"); do
    if grep -q "Started EcommerceApplication" "$BACKEND_LOG" 2>/dev/null; then
        BACKEND_STARTED=true
        break
    fi
    if grep -q "APPLICATION FAILED TO START" "$BACKEND_LOG" 2>/dev/null; then
        break
    fi
    sleep 1
done

# Validar Dashboard
DASHBOARD_STARTED=false
for i in $(seq 1 30); do
    if grep -q "ready in" "$DASHBOARD_LOG" 2>/dev/null; then
        DASHBOARD_STARTED=true
        break
    fi
    if grep -q "ERROR" "$DASHBOARD_LOG" 2>/dev/null; then
        break
    fi
    sleep 1
done

# Validar Store
STORE_STARTED=false
for i in $(seq 1 30); do
    if grep -q "ready in" "$STORE_LOG" 2>/dev/null; then
        STORE_STARTED=true
        break
    fi
    if grep -q "ERROR" "$STORE_LOG" 2>/dev/null; then
        break
    fi
    sleep 1
done

# Relatório de status
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo " 📊 STATUS DOS SERVIÇOS"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

if $BACKEND_STARTED; then
    BOOT_TIME=$(grep "Started EcommerceApplication" "$BACKEND_LOG" | grep -oP '\d+\.\d+ seconds' || echo "?")
    ok "Backend → http://localhost:$PORT_BACKEND ($BOOT_TIME)"
else
    fail "Backend → FALHA (ver .dev-logs/backend.log)"
    tail -20 "$BACKEND_LOG" | head -10
fi

if $DASHBOARD_STARTED; then
    DASH_TIME=$(grep "ready in" "$DASHBOARD_LOG" | grep -oP '\d+\.\d+.*sec' | head -1 || echo "?")
    ok "Dashboard → http://localhost:$PORT_DASHBOARD ($DASH_TIME)"
else
    fail "Dashboard → FALHA (ver .dev-logs/dashboard.log)"
    tail -10 "$DASHBOARD_LOG"
fi

if $STORE_STARTED; then
    STORE_TIME=$(grep "ready in" "$STORE_LOG" | grep -oP '\d+\.\d+.*sec' | head -1 || echo "?")
    ok "Store → http://localhost:$PORT_STORE ($STORE_TIME)"
else
    fail "Store → FALHA (ver .dev-logs/store.log)"
    tail -10 "$STORE_LOG"
fi

echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""

# 8. Gerar relatório de erros
generate_report() {
    local has_errors=false

    cat > "$REPORT" << 'HEADER'
# 🔴 Relatório de Erros — Dev Startup

> Gerado automaticamente pelo `start_apps.sh`.
> Verifique os logs completos em `.dev-logs/`.

HEADER

    echo "**Gerado em:** $(date '+%Y-%m-%d %H:%M:%S')" >> "$REPORT"
    echo "" >> "$REPORT"

    # Backend
    local backend_errors
    backend_errors=$(grep -E "(\] ERROR |\] FATAL |FAILED TO START|APPLICATION FAILED|Caused by: [a-z])" "$BACKEND_LOG" 2>/dev/null | grep -v "common frames omitted" | head -20 || true)

    if [ -n "$backend_errors" ]; then
        has_errors=true
        cat >> "$REPORT" << 'EOF'
## ❌ Backend (API)

```
EOF
        echo "$backend_errors" >> "$REPORT"
        echo '```' >> "$REPORT"
        echo "" >> "$REPORT"
    fi

    # Dashboard
    local dashboard_errors
    dashboard_errors=$(grep -iE "ERROR|error|failed|ENOENT|EACCES" "$DASHBOARD_LOG" 2>/dev/null | grep -v "npm warn" | head -10 || true)

    if [ -n "$dashboard_errors" ]; then
        has_errors=true
        cat >> "$REPORT" << 'EOF'
## ❌ Dashboard Admin

```
EOF
        echo "$dashboard_errors" >> "$REPORT"
        echo '```' >> "$REPORT"
        echo "" >> "$REPORT"
    fi

    # Store
    local store_errors
    store_errors=$(grep -iE "ERROR|error|failed|ENOENT|EACCES" "$STORE_LOG" 2>/dev/null | grep -v "npm warn" | head -10 || true)

    if [ -n "$store_errors" ]; then
        has_errors=true
        cat >> "$REPORT" << 'EOF'
## ❌ Store (Loja)

```
EOF
        echo "$store_errors" >> "$REPORT"
        echo '```' >> "$REPORT"
        echo "" >> "$REPORT"
    fi

    if ! $has_errors; then
        echo "## ✅ Nenhum erro crítico detectado" >> "$REPORT"
        echo "" >> "$REPORT"
        echo "Todos os serviços iniciaram sem erros críticos nos logs." >> "$REPORT"
    fi
}

generate_report

# Verificar se há erros no relatório
if grep -q "❌" "$REPORT"; then
    warn "Verifique o relatório de erros!"
else
    ok "Todos os serviços iniciaram com sucesso!"
fi

echo ""
echo " 📄 Relatório: $REPORT"
echo " 📁 Logs: .dev-logs/"
echo ""
echo " 🌐 Acesse:"
echo "   - Backend:  http://localhost:$PORT_BACKEND"
echo "   - Dashboard: http://localhost:$PORT_DASHBOARD"
echo "   - Store:     http://localhost:$PORT_STORE"
echo ""
echo " Para parar tudo:"
echo "   kill $BACKEND_PID $DASHBOARD_PID $STORE_PID"
echo "   docker compose down"
echo ""

# Manter processo em segundo plano
wait