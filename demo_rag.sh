#!/bin/bash

# Colores para output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

echo -e "${BLUE}=== Iniciando Demo Multi-Query RAG Expansion ===${NC}"

# 1. Verificar/Iniciar Base de Datos
echo -e "\n${BLUE}[1/4] Preparando Base de Datos Vectorial (Reset)...${NC}"
docker rm -f -v springai-rag-pgvector || true
./start-postgres.sh
sleep 5

# 2. Iniciar Aplicación Spring Boot
echo -e "\n${BLUE}[2/4] Iniciando Aplicación Spring Boot (Background)...${NC}"
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Djava.util.Arrays.useLegacyMergeSort=true" > app.log 2>&1 &
APP_PID=$!

echo "Esperando a que la aplicación inicie (30 segundos)..."
# Simple wait loop checking for port 8080
for i in {1..40}; do
    if grep -q "Started DemoApplication" app.log; then
        echo -e "${GREEN}Aplicación iniciada exitosamente.${NC}"
        break
    fi
    sleep 1
done

# Check if app is actually running
if ! ps -p $APP_PID > /dev/null; then
    echo "Error: La aplicación falló al iniciar. Revisa app.log"
    cat app.log
    exit 1
fi

sleep 5

# 3. Ingesta de Datos
echo -e "\n${BLUE}[3/4] Activando Ingesta de Documentos (ETL)...${NC}"
echo "Procesando src/main/resources/data/report.pdf..."
INGEST_RESPONSE=$(curl -s -X POST http://localhost:8080/api/ingest)
echo -e "Respuesta del Servidor: ${GREEN}$INGEST_RESPONSE${NC}"
echo -e "\n${BLUE}--- Logs de Ingesta ---${NC}"
grep -A 20 "Starting ingestion" app.log | grep -v "cmap table" | sed 's/^/  /'

# 4. Prueba RAG (Question Answering)
QUESTION="Which segment had the highest revenue?"
echo -e "\n${BLUE}[4/4] Probando RAG con Multi-Query Expansion...${NC}"
echo -e "Pregunta: '$QUESTION'"
echo "Enviando petición..."

START_TIME=$(date +%s%N)
ANSWER=$(curl -s "http://localhost:8080/api/rag?question=Which%20segment%20had%20the%20highest%20revenue?")
END_TIME=$(date +%s%N)
ELAPSED=$(echo | awk "{print ($END_TIME - $START_TIME) / 1000000000}")

echo -e "\n${BLUE}--- Logs de RAG: Expansión de Consultas ---${NC}"
grep "Expanding query" app.log | tail -n 1 | sed 's/^/  /'
grep "Generated .* queries total:" app.log | tail -n 1 | sed 's/^/  /'

echo -e "\n${BLUE}--- Logs de RAG: Recuperación ---${NC}"
grep "Retrieved .* unique documents" app.log | tail -n 1 | sed 's/^/  /'
echo "  Primeros 3 fragmentos recuperados:"
grep "Doc ID:" app.log | head -n 3 | sed 's/^/  /'

echo -e "\n${GREEN}=== RESPUESTA GENERADA (${ELAPSED}s) ===${NC}"
echo -e "$ANSWER"
echo -e "${GREEN}=====================================${NC}"

# Cleanup
echo -e "\n${BLUE}Deteniendo aplicación y limpiando recursos...${NC}"
kill $APP_PID
echo "Eliminando contenedor y volúmenes de base de datos..."
docker rm -f -v springai-rag-pgvector || true
echo "Demo finalizada. Ambiente limpio."
