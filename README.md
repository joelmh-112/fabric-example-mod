# CobbleTournaments 🏆

Mod de Minecraft para **Fabric 1.21.1** que añade un sistema completo de torneos Round Robin (todos contra todos) para servidores de Cobblemon.

## 📋 Descripción

CobbleTournaments permite a los administradores de servidores organizar torneos competitivos de Cobblemon con sistema de puntos. Los jugadores pueden inscribirse con sus equipos Pokémon, y el mod captura un "snapshot" de su party en el momento de registro para verificar que usen el mismo equipo durante todo el torneo.

### Características Principales

- ✅ **Sistema Round Robin**: Genera automáticamente todos los emparejamientos posibles
- ✅ **Gestión de Inscripciones**: Periodos de inscripción abiertos/cerrados
- ✅ **Captura de Equipos**: Guarda el equipo Cobblemon de cada jugador al inscribirse
- ✅ **Verificación de Equipos**: Comprueba que los jugadores usen el equipo registrado
- ✅ **Sistema de Puntuación**: Tabla de posiciones con múltiples criterios de desempate
- ✅ **Interacción con NPCs**: Registradores interactivos con menús clickeables
- ✅ **Persistencia de Datos**: Todos los torneos se guardan automáticamente
- ✅ **Historial**: Los torneos finalizados se archivan para consulta futura

## 🎮 Estados del Torneo

Un torneo pasa por diferentes estados:

1. **CREATED**: Torneo creado pero inscripciones cerradas
2. **OPEN**: Inscripciones abiertas, los jugadores pueden unirse
3. **RUNNING**: Torneo en curso, se pueden registrar resultados
4. **ENDED**: Torneo finalizado y archivado

## 📦 Requisitos

- Minecraft 1.21.1
- Fabric Loader ≥ 0.16.2
- Fabric API
- Cobblemon
- Java 21+

## 🛠️ Instalación

1. Descarga el archivo `.jar` del mod
2. Colócalo en la carpeta `mods` de tu servidor/cliente Fabric
3. Asegúrate de tener Fabric API y Cobblemon instalados
4. Reinicia el servidor

## 📖 Comandos

### Comandos de Administrador

| Comando | Descripción |
|---------|-------------|
| `/torneo create <nombre>` | Crea un nuevo torneo y lo activa |
| `/torneo open` | Abre las inscripciones del torneo activo |
| `/torneo close` | Cierra las inscripciones |
| `/torneo start` | Inicia el torneo y genera los matches Round Robin |
| `/torneo end` | Finaliza el torneo y lo archiva |
| `/torneo add <nombre>` | Añade un participante offline (para jugadores sin cuenta en el servidor) |
| `/torneo win <ganador> <perdedor> [vivosG] [vivosP]` | Registra una victoria simple |
| `/torneo result <jugadorA> <jugadorB> <ganador> [puntosG] [puntosP] [vivosG] [vivosP]` | Registra un resultado detallado con puntos personalizados |
| `/torneo resultname <nombreA> <nombreB> <ganador> [puntosG] [puntosP] [vivosG] [vivosP]` | Como `result` pero usando nombres en vez de entidades |
| `/torneo checkteam <jugador> [modo] [orden]` | Verifica si el jugador usa el equipo registrado |

**Modos de verificación para `checkteam`:**
- `species_level`: Solo verifica especie y nivel
- `species_level_moves`: Verifica especie, nivel y movimientos (predeterminado)
- `full`: Verificación completa (incluye IVs, EVs, naturaleza, etc.)

**Parámetro orden:**
- `true`: El orden de los Pokémon en el equipo debe coincidir
- `false`: No importa el orden (predeterminado)

### Comandos de Jugador

| Comando | Descripción |
|---------|-------------|
| `/torneo ping` | Verifica que el mod está funcionando |
| `/torneo join` | Te inscribes en el torneo activo (captura tu equipo actual) |
| `/torneo leave` | Sales del torneo (solo durante inscripciones) |
| `/torneo table` | Muestra la tabla de posiciones |
| `/torneo matches` | Lista todos los enfrentamientos y su estado |

## 🎯 Sistema de Puntuación

### Puntos por Defecto
- **Victoria**: 3 puntos
- **Derrota**: 0 puntos

Los administradores pueden asignar puntos personalizados usando el comando `/torneo result`.

### Criterios de Desempate
La tabla de posiciones se ordena por:
1. **Puntos totales** (descendente)
2. **Victorias** (descendente)
3. **Pokémon vivos acumulados** (descendente)
4. **Nombre alfabético** (ascendente)

## 🤖 NPCs Registradores

Puedes crear NPCs interactivos para que los jugadores se inscriban sin usar comandos:

1. Coloca un NPC usando tu plugin/mod de NPCs favorito
2. Añádele la etiqueta (tag): `torneo_registrador`
3. Al hacer clic derecho, el NPC mostrará un menú con opciones:
   - **[Inscribirse]**: Ejecuta `/torneo join`
   - **[Tabla]**: Ejecuta `/torneo table`
   - **[Matches]**: Ejecuta `/torneo matches`

### Ejemplo con comandos
```
/npc create Registrador
/npc tag add torneo_registrador
```

## 📊 Flujo de Trabajo Típico

1. **Crear torneo**:
   ```
   /torneo create Torneo de Primavera 2026
   ```

2. **Abrir inscripciones**:
   ```
   /torneo open
   ```

3. **Los jugadores se inscriben**:
   ```
   /torneo join
   ```

4. **Cerrar inscripciones**:
   ```
   /torneo close
   ```

5. **Iniciar el torneo** (genera matches automáticamente):
   ```
   /torneo start
   ```

6. **Registrar resultados** después de cada combate:
   ```
   /torneo win <ganador> <perdedor> <pokemonVivos_ganador> <pokemonVivos_perdedor>
   ```

7. **Ver tabla de posiciones**:
   ```
   /torneo table
   ```

8. **Finalizar** (automático cuando todos los matches están jugados, o manual):
   ```
   /torneo end
   ```

## 💾 Almacenamiento

Los datos del torneo se guardan automáticamente en:
```
world/data/torneocobble/
├── index.json                    # Índice de torneos
└── tournaments/
    └── <id_torneo>.json         # Datos de cada torneo
```

Cada torneo incluye:
- Metadatos (nombre, fechas, estado)
- Lista de participantes con snapshots de sus equipos
- Todos los matches y resultados
- Estadísticas completas

## 🔍 Verificación de Equipos

El sistema de **checkteam** es crucial para mantener la integridad del torneo:

```bash
# Verificación estándar (especie + nivel + movimientos)
/torneo checkteam Steve

# Verificación flexible (solo especie y nivel)
/torneo checkteam Steve species_level false

# Verificación estricta (todo, incluyendo IVs/EVs)
/torneo checkteam Steve full true
```

**Salida del comando:**
- ✅ `§aTeam OK` - El equipo coincide con el registrado
- ❌ `§cTeam NO coincide` - Muestra las diferencias detectadas

## 🎨 Características Técnicas

### Arquitectura del Código
```
com.joelmh112.torneocobble/
├── TorneoCobbleMod.java           # Punto de entrada principal
├── command/
│   └── TorneoCommand.java         # Registro de comandos
├── core/
│   ├── TournamentManager.java     # Gestión de torneos
│   ├── RoundRobin.java            # Generación de emparejamientos
│   ├── TeamComparator.java        # Verificación de equipos
│   └── model/
│       ├── Tournament.java         # Modelo de torneo
│       ├── Participant.java        # Modelo de participante
│       ├── Match.java              # Modelo de enfrentamiento
│       └── PartySnapshot.java      # Snapshot de equipo Pokémon
├── cobblemon/
│   └── CobblemonPartySnapshotter.java  # Integración con Cobblemon
├── npc/
│   └── RegistrarNpcListener.java   # Listener para NPCs
└── storage/
    ├── TournamentStorage.java      # Persistencia de datos
    └── TournamentIndex.java        # Índice de torneos
```

### Snapshots de Equipos
Cuando un jugador se inscribe, el mod captura:
- Especies de Pokémon
- Niveles
- Movimientos
- Naturalezas
- IVs y EVs
- Items equipados
- Habilidades
- Shiny status

Esto permite verificaciones flexibles según el nivel de competitividad deseado.

## 🐛 Solución de Problemas

### "No pude leer tu party de Cobblemon"
- Verifica que Cobblemon esté instalado y actualizado
- Asegúrate de que el jugador tenga Pokémon en su equipo

### "Ese duelo no existe"
- Ejecuta `/torneo start` antes de registrar resultados
- Verifica que ambos jugadores estén inscritos

### "El torneo no está en RUNNING"
- Cambia el estado del torneo a RUNNING con `/torneo start`

### Los datos no se guardan
- Verifica los permisos de escritura en la carpeta `world/data/`
- Revisa los logs del servidor para errores de I/O

## 📝 Licencia

Este mod está licenciado bajo MIT License. Ver [LICENSE](LICENSE) para más detalles.

## 👤 Autor

**Joel** (joelmh112)

## 🤝 Contribuciones

¡Las contribuciones son bienvenidas! Si encuentras bugs o tienes ideas para nuevas características, no dudes en abrir un issue o pull request.

## 📮 Soporte

Si necesitas ayuda o tienes preguntas sobre el mod, puedes:
- Abrir un issue en el repositorio
- Consultar la documentación de [Cobblemon](https://cobblemon.com/)
- Revisar la wiki de [Fabric](https://fabricmc.net/wiki/)

---

**¡Disfruta organizando torneos épicos de Cobblemon! 🎮⚔️**
