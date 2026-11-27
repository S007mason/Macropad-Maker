import asyncio
from fastapi import APIRouter, HTTPException
from ..models.params import MacropadParams
from ..generators import pipeline
from ..config.settings import MAX_KEYS

router = APIRouter()
_sem = asyncio.Semaphore(2)  # límite de generaciones CAD simultáneas (CPU/RAM)
TIMEOUT = 90


@router.get("/health")
def health():
    return {"status": "ok", "max_keys": MAX_KEYS}


@router.get("/catalog")
def catalog():
    return pipeline.catalog()


@router.post("/generate")
async def generate(params: MacropadParams):
    try:
        await asyncio.wait_for(_sem.acquire(), timeout=5)
    except asyncio.TimeoutError:
        raise HTTPException(429, "Servicio CAD ocupado, reintenta en unos segundos")
    try:
        res = await asyncio.wait_for(asyncio.to_thread(pipeline.run, params), timeout=TIMEOUT)
        return pipeline.encode(res)
    except asyncio.TimeoutError:
        raise HTTPException(504, "La generación CAD excedió el tiempo máximo")
    except ValueError as e:
        raise HTTPException(422, str(e))
    finally:
        _sem.release()
