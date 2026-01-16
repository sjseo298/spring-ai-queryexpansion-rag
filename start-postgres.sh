#!/bin/bash
CONTAINER_NAME="springai-rag-pgvector"

# Check if container exists
if [ "$(docker ps -a -q -f name=$CONTAINER_NAME)" ]; then
    echo "Container '$CONTAINER_NAME' already exists."
    if [ ! "$(docker ps -q -f name=$CONTAINER_NAME)" ]; then
        echo "Starting existing container..."
        docker start $CONTAINER_NAME
    fi
else
    echo "Creating and starting new container '$CONTAINER_NAME'..."
    docker run -d --name $CONTAINER_NAME -p 5432:5432 -e POSTGRES_PASSWORD=postgres pgvector/pgvector:pg16
fi

echo "PostgreSQL with pgvector is ready on port 5432 (Name: $CONTAINER_NAME)"
