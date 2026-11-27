# Base de datos (PostgreSQL 16 + Flyway)
`users` · `esp32_models` (catálogo) · `projects` (propietario, versión) · `configurations` (una fila por versión: sistema de cableado, modelo ESP32, nº teclas, `print_params` y `params` JSONB) · `generations` (UUID, propietario, ruta en disco, `metadata`/`checks` JSONB) · `generated_files` (nombre, tipo, tamaño, SHA-256).
Los STL **no** se guardan en SQL. Migraciones nuevas: `V2__...sql` en `backend/src/main/resources/db/migration/`.
Copia de seguridad: `docker compose exec db pg_dump -U macropads macropads > backup.sql` y copia de `storage/projects/`.
