#!/bin/bash
cd "$(dirname "$0")"
# Carregar variáveis do arquivo .env (se existir)
if [ -f ../.env ]; then
    export $(grep -v '^#' ../.env | xargs)
fi

# Valores padrão caso não definidos no .env
export DB_URL=${DB_URL:-jdbc:postgresql://localhost:5432/ecommerce_db}
export DB_USER=${DB_USER:-postgres}
export DB_PASSWORD=${DB_PASSWORD:-***REMOVED***}
export DB_NAME=${DB_NAME:-neondb}

export JWT_SECRET=${JWT_SECRET:-***REMOVED***}
export JWT_EXPIRATION_MS=${JWT_EXPIRATION_MS:-86400000}
export ADMIN_EMAIL=${ADMIN_EMAIL:-admin@atelie.com}
export ADMIN_PASSWORD=${ADMIN_PASSWORD:-***REMOVED***}
export FRONTEND_URL=${FRONTEND_URL:-http://localhost:5173}

# Limpeza de processos na porta 8080
echo "Cleaning up port 8080..."
fuser -k 8080/tcp 2>/dev/null || true

# Otimização de Memória para Plano Free (512MB RAM)
# -Xmx384m: Limite máximo de Heap
# -Xss512k: Tamanho da stack por thread
# -XX:MaxMetaspaceSize=128m
export MAVEN_OPTS="-Xmx384m -Xss512k -XX:MaxMetaspaceSize=128m"

mvn spring-boot:run -Dmaven.test.skip=true -Dspring-boot.run.jvmArguments="-Xmx384m -Xss512k" > backend_monitor.log 2>&1 &
echo " Backend starting with memory optimizations... check backend_monitor.log"
