# DMZ Better Fusion (`dmzbetterfusion`) — v1.6.0

Addon cooperativo para **DragonMineZ (Minecraft Forge 1.20.1)** con espectáculos visuales 3D inspirados en **DBZ, DBS, DBGT y Dragon Ball Daima**, revelación de silueta luminosa estilo anime, curación y Ki al 100% al fusionarse, y equipamiento temporal blindado de armaduras (**Gogeta**, **Vegetto** y **Zamasu Fusión**).

## Características
* **Curación, Ki y Stamina al 100%:** restaura por completo vida, Ki y stamina de ambos jugadores al fusionarse (con re-sincronización automática en ticks 0, 2, 10 y 22).
* **Armaduras temporales blindadas (`MetamoruArmorManager`):**
  * **Danza Metamoru:** equipa `gogeta_armor` (pecho, piernas y pies).
  * **Fusión Pothara por alineamiento dominante:** equipa **`vegetto_armor`** (bueno/neutral) o **`fusion_zamasu_armor`** (malo).
  * Respaldo NBT persistente de tu armadura previa (encantamientos y durabilidad), antidupeo total (`BINDING_CURSE` + `Unbreakable` + purga de cofres/suelo/Armor Stands) y restauración automática al terminar, desconectarte, morir o cerrar el servidor.
* **Espectáculos 3D estilo DBZ / DBS / DBGT / Daima (cero pantallazo blanco):**
  * Cancela el destello blanco cegador del mod base (`AuraRendererMixin`) y usa mezcla alfa estándar con soporte para shaders (`IrisCompat`).
  * **Revelación de silueta luminosa (`GodRitualShellEffectMixin`):** envuelve el cuerpo del guerrero en un resplandor anime que se disuelve suavemente para revelar su armadura.
  * **Metamoru:** chispa horizontal (DBZ), torbellino prismático + doble hélice Goku/Vegeta (DBS: Broly), destellos carmesí-dorado (DBGT) y motas luminosas ascendentes de disipación suave (Daima).
  * **Pothara:** atracción magnética de dos haces, pilar vertical recto de luz divina con relámpagos ramificados (DBZ), identidad propia para Vegetto y Aro Divino de Luz para Zamasu Fusión (DBS), ondas concéntricas orgánicas en el suelo y motas flotantes al disiparse (Daima).
* **Comandos de prueba (`/betterfusion`, OP):**
  * `/betterfusion testfx metamoru`
  * `/betterfusion testfx pothara_good`
  * `/betterfusion testfx pothara_evil`
  * `/betterfusion restore [jugador]`

## Compilación
1. Asegúrate de tener `dragonminez-2.2.1.jar` en `libs/`.
2. Ejecuta `Tasks > build > build` en Gradle.
3. Copia `build/libs/DMZBetterFusion-1.6.0.jar` a la carpeta `mods` del host y de tus amigos (protocolo de red `3`).
