# Instalación
Requisitos: Docker + Docker Compose (o Java 21, Maven 3.9, Python 3.10+, Node 20, PostgreSQL 16).

1. `cp .env.example .env` y edita `POSTGRES_PASSWORD`, `JWT_SECRET` (≥ 32 caracteres aleatorios).
2. `docker compose up --build` (o `scripts/start.sh` / `scripts/start.bat`).
3. Flyway aplica `V1__init.sql` al arrancar el backend (migraciones automáticas).
4. Accede a **http://localhost:5173**, registra un usuario.
5. Primer macropad: deja los valores por defecto (3 × 4, 12 teclas, ESP32 DevKit V1) → **Generar** → rota el modelo → **Exportar ZIP**.
6. Comprobación: `scripts/health-check.sh` (el CAD solo expone 8001 dentro de la red de Compose; para llamarlo desde fuera añade `ports: ["8001:8001"]` temporalmente).

Tests: `cd cad-service && pytest` · `cd backend && mvn test`.
