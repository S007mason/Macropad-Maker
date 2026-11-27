import pytest
from fastapi.testclient import TestClient
from app.main import app
from app.models.params import MacropadParams
from app.generators import pipeline

client = TestClient(app)


@pytest.mark.parametrize("system", ["internal", "copper"])
def test_default_3x4(system):
    r = pipeline.run(MacropadParams(wiring={"system": system}))
    assert r["ok"], [c for c in r["checks"] if c["level"] == "error"]
    for f in ("placa_superior.stl", "capa_intermedia.stl", "base_inferior.stl", "ensamblaje.stl",
              "esquema_cableado.png", "instrucciones_montaje.pdf"):
        assert len(r["files"][f]) > 500


def test_disabled_keys_reduce_count():
    r = pipeline.run(MacropadParams(layout={"rows": 2, "cols": 3, "disabled": [[0, 1]]}))
    assert len(r["meta"]["keys"]) == 5


def test_key_limit():
    r = pipeline.run(MacropadParams(layout={"rows": 12, "cols": 12}))
    assert not r["ok"]


def test_api_health_and_generate():
    assert client.get("/health").json()["status"] == "ok"
    res = client.post("/generate", json={"layout": {"rows": 1, "cols": 2}})
    assert res.status_code == 200 and res.json()["ok"]
