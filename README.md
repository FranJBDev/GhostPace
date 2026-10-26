# 🏃 GhostPace: Run & Ghost Duel (Android App)

**GhostPace** es una aplicación moderna y completa de running para Android desarrollada en **Kotlin** con **Jetpack Compose**, diseñada específicamente con un enfoque de nicho de alto impacto y viralidad para destacar en la Google Play Store.

---

## 🎯 Enfoque de Nicho para la Play Store: "¿Por qué será popular?"

Las apps de running tradicionales (Strava, Nike Run Club, Adidas Running) compiten en el mismo terreno saturado de números y métricas aburridas. **GhostPace** rompe el molde atacando tres dolores y deseos clave de los corredores:

1. **El "Modo Duelo Fantasma" (Ghost Runner Mode - Gamificación Solitaria)**:
   - Al marcar cualquier ruta como favorita, tu mejor tiempo se convierte en tu **"Corredor Fantasma"**.
   - Al volver a correr esa ruta, la app proyecta la posición en tiempo real del fantasma en el mapa y te avisa por pantalla y audio si vas ganando o perdiendo (`+35 m por delante 🏆` o `-15 m por detrás ⚡`).
   - Esto convierte el entrenamiento diario en una experiencia competitiva tipo *Time Attack de Mario Kart*, creando un hábito diario adictivo.

2. **Metrónomo y Sincronizador de Cadencia (Cadence Beats)**:
   - Más del 70% de las lesiones en corredores son por "overstriding" (dar pasos muy largos y lentos a menos de 155 SPM).
   - GhostPace incluye un generador rítmico acústico PCM (150 a 190 SPM) que corre de fondo junto con la música del corredor para mantener la cadencia ideal recomendada por fisioterapeutas (170-180 SPM).

3. **Viral Social Share Cards (Estilo Cyber-Glow)**:
   - En lugar de capturas de pantalla monótonas, genera directamente en el dispositivo una **tarjeta gráfica de alta definición (1080x1350)** con estética cyberpunk/neón, el trazado luminoso de la ruta GPS, insignias ("FANTASMA DERROTADO", "RÉCORD PERSONAL") y botón directo para compartir en historias de Instagram, WhatsApp y TikTok.

---

## 🚀 Características Implementadas

* 📍 **Monitoreo GPS en tiempo real con Google Maps**:
  - `ForegroundService` con `FusedLocationProviderClient` que sigue grabando la ruta incluso con la pantalla apagada o el móvil bloqueado.
  - Trazado de ruta en línea neón interactiva con `maps-compose`.
* 🗣️ **Audio Coach Sintético en Auriculares**:
  - Motor `TextToSpeech` nativo que te anuncia cada kilómetro, tu ritmo actual y los metros que te separan de tu fantasma sin necesidad de mirar la pantalla.
  - Botón minimalista de volumen en la barra superior para activar o silenciar en 1 toque.
* ⚔️ **Retos Fantasma P2P por Enlace y Código Visual (Sin Servidor)**:
  - En la sección de Rutas Favoritas, toca "Retar a un amigo" para generar un código compacto (`GPACE:...`) o matriz visual lista para WhatsApp/Telegram.
  - El amigo presiona "Importar" y la ruta queda lista para que intente vencer tu tiempo.
* 🔥 **Evolución de la Estela Fantasma (Rachas Limpias)**:
  - Sistema de consistencia semanal. Tu rango y la estela del fantasma en el mapa y en la tarjeta social evolucionan automáticamente:
    - *Espectro Cian* (Rango Inicial)
    - *Fantasma Esmeralda* (Constancia)
    - *Fénix Púrpura* (Avanzado)
    - *Fantasma Cósmico Dorado* (Élite Legendario)
* 🎵 **Reproductor de Música y Beats de Cadencia**:
  - Mini-player integrado para controlar música y metrónomo sin salir de la pantalla de carrera.
  - Selector de biblioteca de audio local (`MediaStore`) y generador de pulsos de cadencia (150-190 SPM).
* ⭐ **Rutas Favoritas y Récords**:
  - Guardado con nombre personalizado.
  - Botón "Retar a mi Fantasma en esta Ruta".
* 📱 **Tarjetas Sociales Listas para Redes**:
  - Exportación con `FileProvider` y `Intent.ACTION_SEND` a cualquier app de mensajería o historias de Instagram con tu estela de rango actual.
* 🏆 **Página de Récords y Estadísticas**:
  - Mejor 1K, mejor 5K, carrera más larga, total de kilómetros y duelos ganados.
* 🎨 **Diseño Moderno Cyberpunk Neón**:
  - Jetpack Compose con paleta Cyan `#00F0FF`, Magenta `#FF0055`, Green `#00FF88` y Dark Surface `#0B0E14`.

---

## 🛠️ Cómo Abrir y Ejecutar el Proyecto

1. Abre **Android Studio**.
2. Selecciona **Open** y navega a:
   `/home/franciscojb/AndroidStudioProjects/GhostPace`
3. Agrega tu clave de Google Maps en `app/src/main/AndroidManifest.xml`:
   ```xml
   <meta-data
       android:name="com.google.android.geo.API_KEY"
       android:value="TU_API_KEY_DE_GOOGLE_MAPS" />
   ```
4. Conecta tu teléfono Android o inicia un emulador y presiona **Run (Shift + F10)**.
# GhostPace
