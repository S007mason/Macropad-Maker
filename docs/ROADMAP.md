# ROADMAP — estado al final de la sesión 1

## Terminado y comprobado
- Estructura completa de carpetas y archivos (Docker, Compose, scripts, docs, BD).
- **Servicio CAD**: placa, capa intermedia y base como sólidos válidos de un solo cuerpo; ensamblaje; STL; esquema PNG; PDF de montaje; validaciones (límites, solapes, interferencias, grosores, fabricabilidad, accesibilidad de canales, matriz/GPIO). `pytest`: 5 pruebas OK. Casos probados: 1×1, 5×5 cobre, 6 filas cobre, escalonado + huecos, layout personalizado, ESP32-S3.
- **Frontend**: `vite build` OK. Formulario completo, vistas, ocultar/mostrar, colores, explosionada, pistas/canales, ESP32.

## Escrito pero SIN ejecutar en esta sesión (verificar primero)
1. **Backend Java**: no había Maven ni `javac` en el entorno → nunca se compiló. Esperable: algún error menor de compilación/import. Primer paso: `cd backend && mvn -q package`.
2. **Docker Compose**: no se levantó. Verificar build de las 4 imágenes y que Flyway migra.
3. **Integración frontend ↔ backend ↔ CAD** y el visor 3D en un navegador real (solo compilado).
4. Contrato JSON de `/api/generate` (ver `Dtos.java` y `pipeline.encode`).

## Pendiente
- Etapa 3: soportes/patas, tornillería con tuerca/inserto en placa, estabilizadores y teclas > 1u, encaje labio base↔intermedia.
- Etapa 4: etiquetas de pista grabadas en la pieza; esquema con pestaña de soldadura por pin.
- Etapa 5: modelos exactos de ESP32 (medir placas reales), diodos en el esquema, otros controladores.
- Etapa 6: lista de generaciones por proyecto en la UI, historial de versiones.
- Etapa 7: HTTPS en Compose (Caddy), backups automáticos, cuotas, rate limit distribuido, verificación de email, tests de integración Java.

## Errores/limitaciones conocidas
- Los canales de cableado interno son abiertos por abajo (accesibles), pero la pieza solo es imprimible con la cara inferior hacia arriba o con soportes: orientar al laminar.
- Altura mínima de la capa intermedia se amplía automáticamente al necesario para el ESP32 (se avisa en `checks`).
- Con >5 filas en cobre, el compartimento debe ser más profundo (`LANES_OVERFLOW`).
- Las dimensiones de los ESP32 son de referencia.
- No hay conmutador de color ni de transparencia por pieza más allá de ocultar/mostrar.
