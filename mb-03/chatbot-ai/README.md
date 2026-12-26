# HUUMOD-AI

AI Chatbot platform built with Java 25, Spring Boot, Spring AI, React, TypeScript and RAG.

## Architecture

- TV1 Knowledge: document and knowledge-base management
- TV2 AI Engine: LLM, embedding and prompt integrations
- TV3 RAG: ingestion and retrieval pipeline
- TV4 Chat: conversations and messages
- TV5 Platform: contract, identity and the single Spring Boot application
- TV6 Web App: React + TypeScript + Vite frontend

This is a Modular Monolith. Only `tv5-platform/app` is an executable Spring Boot application. TV6 is a separate Node.js application in the same repository.

## Requirements

- JDK 25
- Maven 3.9+
- Node.js 22+
- Docker Engine and Docker Compose

## Backend development

1. Copy `.env.example` to `.env` and set `GEMINI_API_KEY` and database credentials.
2. Start infrastructure: `docker compose up -d postgres redis qdrant`
3. Build backend: `mvn clean install -DskipTests`
4. Run app: `mvn -pl tv5-platform/app spring-boot:run`

Backend base URL: `http://localhost:8080/api/v1`

System endpoint: `GET http://localhost:8080/api/v1/system`

Health endpoint: `GET http://localhost:8080/api/v1/actuator/health`

## Frontend development

```bash
cd tv6-web-app
cp .env.example .env
npm install
npm run dev
```

Frontend dev server: `http://localhost:5173`

Vite proxies `/api` to `http://localhost:8080`.

## Docker deployment

```bash
cp .env.example .env
# Edit .env and provide a valid GEMINI_API_KEY and DB_PASSWORD
docker compose up -d --build
```

Open `http://localhost`.

## Important implementation notes

This archive provides the initial project scaffold, Maven module boundaries, infrastructure configuration and a minimal frontend shell. It is not yet a complete production chatbot. The RAG ingestion/retrieval workflow, JWT flows, conversation persistence APIs, streaming chat endpoint, document lifecycle, authorization and production hardening must be implemented and tested in their respective modules.

Verify Spring AI starter artifact availability and compatibility with the selected Spring Boot/Spring AI versions in Maven Central before upgrading or pinning versions for production.
