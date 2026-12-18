# La nostalgia de PlayBook de BlackBerry

Recreación *clean-room* nativa para Android (**Kotlin + Jetpack Compose**) inspirada en la experiencia clásica de **BlackBerry PlayBook (Tablet OS)** para tablets en orientación horizontal.

Todo el código, vectores, degradados metálicos, biseles y animaciones están construidos desde cero en Jetpack Compose sin utilizar binarios ni activos propietarios.

---

## Arquitectura Modular

- **`:app`** — Punto de entrada e integración general de la suite.
- **`:design-system`** — Sistema visual inspirado en Tablet OS: biseles oscuros, gradientes metálicos/grafito, barra superior fija e iconografía vectorial propia.
- **`:launcher-playbook`** — Launcher horizontal con carrusel superior de tarjetas activas multitarea y bandeja inferior de aplicaciones por categorías (*All*, *Favorites*, *Media*, *Games*).
- **`:app-calculator`** — Calculadora clásica estilo PlayBook con teclas biseladas en relieve 3D, pantalla de alto contraste y modo científico.
- **`:app-clock`** — Reloj de escritorio/mesita de noche, alarmas, cronómetro y temporizador.
- **`:app-calendar`** — Calendario de pantalla ancha con panel lateral y vistas mensual/diaria.
- **`:app-messages-hub`** — Bandeja de mensajes y correo en vista dividida (lista + detalle).
- **`:app-contacts`** — Libreta de contactos en doble columna.
- **`:app-notes-memos`** — Cuaderno de notas, memos y tareas optimizado para tablet.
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
