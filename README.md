# ExodeHolograms

Hologramas animados tipo *render* para Minecraft **1.21 → 26.2** (Paper / Spigot / Purpur).

En lugar de líneas de texto estáticas, cada holograma es una escena animada en 3D:
un ítem central (por defecto un libro encantado) con ítems que orbitan a su alrededor
y se **fusionan visualmente** con él, con partículas de encantamiento en el momento
de la fusión.

## ¿Por qué no baja el TPS?

- Usa **Display Entities** (ItemDisplay / TextDisplay) con la **interpolación nativa
  del cliente**: el servidor solo envía un paso de transformación cada `update-period-ticks`
  (10 ticks por defecto) y el cliente anima el movimiento a 60+ FPS por su cuenta.
- **Una sola tarea global** para todos los hologramas, no una tarea por holograma.
- **Culling por distancia**: si no hay jugadores a menos de `view-distance` bloques,
  el holograma no se procesa (costo cero).
- Sin NMS, sin reflection, sin packets manuales: 100 % API de Bukkit/Paper, por eso
  funciona igual en 1.21.x y en las versiones 26.x (nuevo esquema de numeración de Mojang).

## Compilar

Requisitos: **JDK 21** y **Maven**.

```bash
mvn clean package
```

El jar queda en `target/ExodeHolograms-1.0.0.jar`. Cópialo a la carpeta `plugins/` del servidor.

## Comandos (`/eholo`, permiso `exodeholograms.admin`)

| Comando | Descripción |
|---|---|
| `/eholo create <nombre> [animacion]` | Crea un holograma en tu posición (con ítems de demo) |
| `/eholo delete <nombre>` | Elimina un holograma |
| `/eholo list` | Lista los hologramas |
| `/eholo movehere <nombre>` | Mueve el holograma a tu posición |
| `/eholo additem <nombre>` | Añade el ítem de tu mano a la animación |
| `/eholo clearitems <nombre>` | Quita los ítems orbitales |
| `/eholo setcore <nombre>` | Usa el ítem de tu mano como núcleo |
| `/eholo settext <nombre> <texto>` | Texto flotante encima (colores con `&`) |
| `/eholo animation <nombre> <tipo>` | Cambia la animación |
| `/eholo reload` | Recarga configuración y hologramas |

## Animaciones

- **FUSION** — los ítems orbitan y convergen hacia el libro encantado, que crece al
  absorberlos, con partículas de encantamiento (la animación estrella).
- **ORBIT** — órbita constante alrededor del núcleo.
- **SPIN** — el núcleo gira con inclinación dinámica.
- **FLOAT** — flotación suave con rotación lenta.
- **PULSE** — pulso de escala con partículas de portal.

## Configuración (`config.yml`)

```yaml
update-period-ticks: 10   # ticks entre pasos (más alto = menos carga, igual de fluido)
view-distance: 48         # distancia de visibilidad/animación en bloques
particles: true           # partículas decorativas
```

Los hologramas se guardan en `plugins/ExodeHolograms/holograms.yml` y sobreviven a reinicios.
