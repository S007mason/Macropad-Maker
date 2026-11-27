# Servicio CAD (Python)
FastAPI + CadQuery/OpenCascade. Recibe la definición paramétrica del macropad y devuelve STL, esquema PNG, PDF y metadatos.

    pip install -r requirements.txt
    uvicorn app.main:app --port 8001
    pytest

Endpoints: `GET /health`, `POST /generate` (ver `app/models/params.py`), `GET /catalog`.
