# RETUMBÓN RD — LM Produce

**RETUMBÓN RD** (`com.lmproduce.retumbonrd`, versión `1.0`) es un reproductor de música local con **DSP profesional en tiempo real** para Android, construido en **Kotlin + Jetpack Compose + Media3 (ExoPlayer)** con estilo **negro puro (`#000000`) + rojo carmesí (`#E51919` / `#FF3636`)**, 100 % en español.

Reproduce **exclusivamente música guardada en el teléfono** mediante `MediaStore` — **sin radio, sin emisoras y sin streaming**.

---

## Las 9 pantallas principales + flujo de entrada

Flujo al **primer inicio** (cero reproductor ni controles visibles hasta completarlo):
**`BIENVENIDA (~1 s)` → `TÉRMINOS Y CONDICIONES` → `CONFIGURACIÓN INICIAL` → `BIBLIOTECA`**

Inicios posteriores (cuando los términos y la configuración inicial ya fueron completados):
**`BIENVENIDA (~1 s)` → `BIBLIOTECA`**

Barra fija inferior en pantallas principales: **`INICIO · MI MÚSICA · BUSCAR · DSP · AJUSTES`**

1. **BIENVENIDA** (`SplashScreen`): fondo negro puro, logo discreto (bocina gris en círculo con onda roja), «RETUMBÓN RD», «POTENCIA PARA TU MÚSICA» y «Tecnología de reconstrucción de bajos». Dura ~1 segundo sin bloquear mientras la biblioteca carga por detrás.
2. **TÉRMINOS Y CONDICIONES** (`TermsConditionsScreen`): tarjeta oscura con viñetas sobre música 100 % local, privacidad sin nube ni recolección de datos y advertencia de volumen seguro; casilla `«Acepto los términos y la política de privacidad»` y botón `«ACEPTAR Y CONTINUAR»` desactivado hasta marcar la casilla.
3. **CONFIGURACIÓN INICIAL** (`InitialSetupScreen`): `«CONFIGURA TU APP — Solo la primera vez»` con 5 interruptores rojos (`Permitir acceso a mi música`, `Motor de bajo activado`, `Límite de volumen seguro 90%`, `Protección de bocinas`, `Buscar portadas automáticamente`) y botón `«EMPEZAR A ESCUCHAR»`.
4. **BIBLIOTECA** (`LibraryScreen` — pestaña `MI MÚSICA`): 6 tarjetas limpias (`REPRODUCIR TODO`, `LISTAS`, `CANCIONES`, `ARTISTAS`, `ÁLBUMES` y `ALTA RESOLUCIÓN` con detección FLAC/WAV/ALAC/24-bit), búsqueda y filtros optimizados fuera del hilo principal para +10 000 canciones.
5. **REPRODUCTOR** (`PlayerScreen` — pestaña `INICIO`): portada grande, título y artista, barra roja de progreso, controles completos (`Aleatorio`, `Anterior`, `Pausa/Reproducir`, `Siguiente`, `Repetir`) y accesos directos a `DSP` y `ECUALIZADOR`.
6. **DSP — MOTOR DE BAJO** (`BassEngineScreen` — pestaña `DSP`): pastilla `MOTOR DE BAJO ACTIVO`, porcentaje grande `0–100%`, perilla metálica `INTENSIDAD`, medidor de nivel en vivo de 24 barras rojas y perillas `CORTE` (`35–80 Hz`, ref. `45 Hz`) y `ANCHO` (`0–100%`, ref. `50%`).
7. **EQ 31 BANDAS** (`EqualizerScreen`): todas las **31 bandas ISO** (`20 Hz – 20 kHz`, rango `+8 / 0 / -8 dB`) en una sola rejilla continua con desplazamiento horizontal, pre-amplificador anti-distorsión automático, interruptor maestro y 6 presets exactos (`Plano`, `Bajo`, `Musicólogo`, `Bachata`, `Dembow`, `Personalizado`).
8. **EFECTOS ESPACIALES** (`EffectsScreen`): acceso `← DSP RACK` / `SALIDA`, tarjeta `REFUERZO DE BAJO / REVERB` (`14 MS PRE-DELAY · 4 COMB + 2 ALL-PASS` tipo Schroeder) y tarjeta `MEJORADOR / EXPANSOR ESTÉREO` (`35 MS PRE-DELAY · RT60 1.5–2 S` con amortiguación HF y limitador wet).
9. **AJUSTES** (`SettingsScreen` — pestaña `AJUSTES`): las 9 opciones útiles con interruptores rojos (`Motor de bajo activado`, `Protección de bocinas`, `Límite de volumen seguro 90%`, `Cambios suaves`, `Fundido cruzado`, `Reproducción sin pausas`, `Temporizador`, `Mantener pantalla encendida`, `Restablecer ajustes`), más acceso rápido a `Ver los términos` y `Rehacer configuración inicial`, sin selectores de temas ni texto de versión al pie.

---

## Arquitectura DSP en tiempo real y optimización

- **Gain staging limpio y headroom obligatorio**: headroom previo de **-6 dB** + compensación negativa dinámica antes de aplicar EQ de 31 bandas o Motor de Bajo, normalización *Volumen parejo* aplicada pre-DSP, limitador de pico brick-wall real con envolvente (`-1 dBFS`, ataque rápido ~0.5 ms y liberación suave ~80 ms) sin *waveshaping* `tanh`, y rampas exponenciales calibradas a `sampleRate` (~40 ms) para evitar clics y distorsión.
- **Un solo punto de control de volumen**: la barra de volumen usa una curva logarítmica/perceptual directa sobre `STREAM_MUSIC` (sin `LoudnessEnhancer` nativo ni doble escalado PCM), con búferes PCM generosos (`DefaultAudioTrackBufferSizeProvider` / `DefaultLoadControl`) y cero asignaciones o lecturas de reloj dentro de `queueInput`.
- **Navegación estable sin rebotes**: único `NavHost` y único `NavController` de nivel superior (`launchSingleTop`, `restoreState`, `popUpTo` con `saveState`), barra inferior derivada de `currentBackStackEntryAsState()`, estado de pestañas y scroll preservado con `rememberSaveable`, y protección contra doble toque o retroceso fuera de `Lifecycle.State.STARTED`.
- **Rendimiento para bibliotecas masivas (+10 000 canciones)**: escaneo progresivo por lotes en `Dispatchers.IO`, filtros/ordenamientos en `Dispatchers.Default`, caché acotada de carátulas en `Coil` (15 % RAM + 48 MB en disco) y salto automático seguro ante archivos dañados.
- **Herramientas adicionales incluidas**: Modo Fiesta, Prueba de Bocinas (`AudioTrack`), Crear Tono / Cortador de Canciones, Modo Carro, Grabadora de Voz, Bucle A–B, Quita la Voz, Analizador RTA, Control sin Tocar, Modo Bolsillo, Memoria de Volumen por Salida, Android Auto y Widgets `4×2` / `4×1`.
- **Sistema visual y táctil fluido**: controles interactivos con compresión elástica (`0.96f`), brillo carmesí sutil al sostener, botón Reproducir/Pausa con transformación geométrica, interruptores con deslizamiento elástico (`RetumberoSwitch`), perillas con inercia rotatoria y rebote en los extremos, curva EQ y barras de espectro a 60 fps reales en `Canvas`/`DrawScope`, conos de subwoofer reactivos en vivo al golpe del bajo, transición de carátula compartida hacia el Reproductor, vibración táctil configurable desde `Ajustes` y adaptación automática para ahorro de energía o escala de animación reducida.

---

## Compilación y pruebas

```bash
gradle assembleDebug
gradle testDebugUnitTest
```

En GitHub Actions el proyecto compila mediante `./gradlew assembleDebug` y `./gradlew testDebugUnitTest` (`.github/workflows/build.yml`).
