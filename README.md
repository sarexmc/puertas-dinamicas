# Puertas de Búnker (Fabric 1.21.1)

Mod aparte que reutiliza texturas, sonidos y la animación de apertura de la puerta del RuletaFanProject,
pero con tamaño configurable (de 3x2 hasta 16x16).

## Uso
- Pestaña creativa "Puertas de búnker": tamaños predefinidos (editables en `config/puertasbunker.json`, campo `presets`).
- Cualquier tamaño: `/puertabunker <ancho> <alto>` (nivel 2). Ancho mínimo 3, alto mínimo 2, máximo 16.
- Al colocarla, el bloque que clickeas es la esquina inferior izquierda (vista desde el frente) y la puerta crece a la derecha y arriba. El frente mira hacia ti.
- Click derecho abre/cierra; también responde a redstone (cualquier celda).
- Al romper cualquier parte, se rompe toda y suelta 1 ítem con el mismo tamaño (en survival).

## Config (`config/puertasbunker.json`)
`presets`, `abrirConClic`, `soloOperadores`, `cierreAutomaticoSegundos`, `estirarTextura`
(false = textura a escala original recortada; true = textura estirada para llenar toda la puerta).

## Compilar
Sube el repo a GitHub: la Action `build` genera el .jar en Artifacts (no necesita gradlew).

## Créditos
Texturas y sonidos de la puerta: RuletaFanProject (licencia CC BY-NC-SA 4.0 del proyecto original).
