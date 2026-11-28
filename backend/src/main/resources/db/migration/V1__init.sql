CREATE TABLE users (
  id BIGSERIAL PRIMARY KEY,
  email VARCHAR(190) NOT NULL UNIQUE,
  display_name VARCHAR(80) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  token_version INT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE esp32_models (
  id VARCHAR(40) PRIMARY KEY,
  name VARCHAR(80) NOT NULL,
  length_mm NUMERIC(6,2) NOT NULL,
  width_mm NUMERIC(6,2) NOT NULL,
  notes TEXT
);
INSERT INTO esp32_models VALUES
 ('esp32_devkit_v1_30','ESP32 DevKit V1 (30 pines)',51.5,28.5,NULL),
 ('esp32_devkitc_v4','ESP32-DevKitC V4',54.4,27.9,NULL),
 ('esp32_s3_devkitc_1','ESP32-S3-DevKitC-1',69.6,25.4,NULL),
 ('custom','Personalizado',50.0,25.0,'Dimensiones configurables');

CREATE TABLE projects (
  id BIGSERIAL PRIMARY KEY,
  owner_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  name VARCHAR(80) NOT NULL,
  description VARCHAR(500),
  version INT NOT NULL DEFAULT 1,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_projects_owner ON projects(owner_id);

-- Configuración completa (dimensiones, cableado, ESP32, parámetros de impresión) versionada por proyecto
CREATE TABLE configurations (
  id BIGSERIAL PRIMARY KEY,
  project_id BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
  version INT NOT NULL,
  wiring_system VARCHAR(20) NOT NULL,
  esp32_model_id VARCHAR(40) REFERENCES esp32_models(id),
  key_count INT NOT NULL,
  width_mm NUMERIC(7,2),
  depth_mm NUMERIC(7,2),
  height_mm NUMERIC(7,2),
  print_params JSONB,
  params JSONB NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (project_id, version)
);

CREATE TABLE generations (
  id UUID PRIMARY KEY,
  owner_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  project_id BIGINT REFERENCES projects(id) ON DELETE SET NULL,
  configuration_id BIGINT REFERENCES configurations(id) ON DELETE SET NULL,
  status VARCHAR(20) NOT NULL,
  storage_path VARCHAR(400) NOT NULL,
  metadata JSONB,
  checks JSONB,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_generations_owner ON generations(owner_id);

CREATE TABLE generated_files (
  id BIGSERIAL PRIMARY KEY,
  generation_id UUID NOT NULL REFERENCES generations(id) ON DELETE CASCADE,
  file_name VARCHAR(120) NOT NULL,
  content_type VARCHAR(80) NOT NULL,
  size_bytes BIGINT NOT NULL,
  sha256 CHAR(64) NOT NULL,
  UNIQUE (generation_id, file_name)
);
