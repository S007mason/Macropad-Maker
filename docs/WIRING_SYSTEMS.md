# Sistemas de cableado
**A · Interno**: filas por la cara inferior (carril lateral izquierdo común) y columnas por el eje del pin 2 hasta el compartimento. Los canales (5 mm por defecto) están abiertos hacia la base: al quitarla se monta y repara el cableado. Cada tecla tiene una cavidad para diodo/resistencia.
**B · Cinta de cobre**: columnas en guías de la cara **superior** de la capa intermedia, filas en la **inferior**; los pines atraviesan agujeros de Ø2 mm. Cada fila tiene su propio carril lateral (separación `track_gap`) y termina escalonada en el compartimento, sin cruces. El esquema `esquema_cableado.png` identifica cada pista (R0…, C0…) y su GPIO.
Aviso conocido: con muchas filas los carriles necesitan más alto de compartimento (el validador lo indica: `LANES_OVERFLOW`).
