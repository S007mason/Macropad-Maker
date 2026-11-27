# Despliegue
## Seguridad antes de publicar
HTTPS (proxy inverso Caddy/Traefik/nginx con Let's Encrypt; el backend ya respeta `X-Forwarded-*`) · `JWT_SECRET` y contraseñas únicos · CORS acotado (`CORS_ORIGINS`) · no exponer 8001 ni 5432 · límite de peticiones (auth 10/min, generación `max-generations-per-minute` por IP) · autorización por propietario en proyectos y archivos · temporales caducan a las 24 h · copias de seguridad diarias de `pg_dump` + `storage/projects`.
Pendiente de producción: rate limit distribuido (Redis) si hay varias réplicas, cuotas de almacenamiento por usuario, verificación de email.

## Hosting (orientativo: precios y planes cambian, **verifícalos antes de contratar**)
| Opción | Java | Python+CadQuery | Docker/Compose | PostgreSQL | Notas |
|---|---|---|---|---|---|
| **VPS Hetzner** (Cloud, 2–4 vCPU / 4–8 GB) | ✓ | ✓ (imagen propia) | ✓ Compose completo | en el mismo servidor | Mejor precio/RAM; tú gestionas backups y actualizaciones. |
| Railway | ✓ | ✓ | Servicios por Dockerfile | add-on | Cómodo, el coste sube con RAM/CPU de CadQuery. |
| Render | ✓ | ✓ | ✓ | gestionada | Sencillo; planes gratuitos se duermen y no sirven para CAD. |
| Fly.io | ✓ | ✓ | ✓ (máquinas) | Postgres propio/gestionado | Buen control de recursos; más configuración. |
| VPS convencional (OVH, DigitalOcean…) | ✓ | ✓ | ✓ | ✓ | Equivalente a Hetzner según precio. |
CadQuery necesita ~1–2 GB de RAM por generación compleja: reserva ≥ 4 GB en total.
**Recomendación principal:** VPS Hetzner con Docker Compose + Caddy (HTTPS automático). **Alternativa:** Railway (3 servicios + Postgres) si prefieres no administrar el servidor.
No se ha contratado ni desplegado nada.
