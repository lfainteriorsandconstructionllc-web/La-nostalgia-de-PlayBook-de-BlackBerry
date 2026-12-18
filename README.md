# La nostalgia de PlayBook de BlackBerry

Recreación *clean-room* nativa para Android (**Kotlin + Jetpack Compose**) inspirada en la experiencia clásica de **BlackBerry PlayBook (Tablet OS 2.1)** para tablets en orientación horizontal y vertical libre.

Todo el código, los **19 iconos nativos 3D skeuomórficos**, el medallón cromado sobre fibra de carbono, los paneles de cristal ahumado traslúcido, biseles y animaciones están construidos 100% desde cero en Jetpack Compose sin utilizar binarios ni activos propietarios.

---

## Novedades del Launcher y Sistema Visual

- **19 Iconos Nativos 3D Estilo PlayBook OS 2.1:** `Navegador`, `Mensajes`, `Calendario` (con día dinámico), `Contactos`, `Calculadora`, `Reloj`, `GroovyNotes`, `Imágenes`, `Música`, `Videos`, `Video Camera`, `BlackBerry World`, `Docs To Go`, `Print To Go`, `Notas de Voz`, `Clima`, `BB Bridge`, `Archivos` y `Configuración`.
- **Cristal Ahumado Traslúcido + Medallón Cromado 3D:** Tanto el Dock inferior como la bandeja desplegable y las carpetas (`OFFICES` con pestaña diagonal `[X]` a 45°) dejan traslucir el medallón cromado y el tejido de fibra de carbono igual que en Tablet OS 2.1.
- **Modo `✦ Iconos BB` Automático:** Estiliza automáticamente las apps del sistema Android (Cámara, Galería, Archivos, Calculadora, Calendario, Reloj, Contactos, Ajustes, Tienda) con la iconografía 3D clásica de PlayBook (conmutable en 1 toque).
- **Dock Deslizable por Páginas y Menú de Pulsación Larga:** Mantén pulsado cualquier icono (nativo o instalado) para añadir/quitar de **Favoritos**, **fijar en el Dock inferior**, mover a la carpeta **OFFICES** o abrir la información del sistema.
- **Multitarea de Tarjetas Activas con Reflejo:** Carrusel horizontal con reflejo de cristal sobre el escritorio, gesto hacia arriba para descartar ventanas, botón rápido `✕ Cerrar (N)` y barra superior con porcentaje y estado de carga reales de la batería.

---

## Arquitectura Modular

- **`:app`** — Punto de entrada, modo inmersivo completo e integración general de la suite.
- **`:design-system`** — Paleta Tablet OS 2.1, 19 iconos nativos 3D pre-horneados en caché GPU, fondos de fibra de carbono con medallón cromado y barra de estado en tiempo real.
- **`:launcher-playbook`** — Launcher multitarea con carrusel de tarjetas activas, Dock paginado, bandeja de cristal ahumado (*All*, *Favorites*, *Media*, *Games*, *OFFICES*) y panel desplegable superior de Ajustes estilo PlayBook.
- **`:app-calculator`** — Calculadora clásica estilo PlayBook con teclas biseladas en relieve 3D, rollo de papel de historial y modo científico.
- **`:app-clock`** — Reloj analógico/digital de escritorio, alarmas, cronómetro y temporizador.
- **`:app-calendar`** — Calendario de pantalla ancha con panel lateral y vistas mensual/diaria.
- **`:app-messages-hub`** — Bandeja unificada de mensajes y correo en vista dividida.
- **`:app-contacts`** — Libreta de contactos en doble columna.
- **`:app-notes-memos`** — Cuaderno de espiral estilo *GroovyNotes* con pestañas de colores.
- **`:app-media-gallery`** — Galería multimedia de fotos, música y video.
- **`:app-file-browser`** — Explorador de archivos local en doble panel.
- **`:app-browser-shell`** — Navegador web con pestañas basado en `WebView`.

---

## Requisitos y Compilación

- **Android SDK:** `minSdk 26` · `targetSdk 35` · `compileSdk 35`
- **Kotlin:** `2.1.0` · **AGP:** `8.7.3` · **JDK:** 17+

```bash
./gradlew assembleDebug
```

El APK compilado se genera en `app/build/outputs/apk/debug/app-debug.apk`.
