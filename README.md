# Despierta

App de Android que bloquea apps en un horario elegido (por defecto 06:00–08:00) y solo las desbloquea antes si resuelves una serie de problemas de matemáticas. Funciona **sin root** y complementa Bienestar Digital, que sigue aplicando el resto del día.

Interfaz neón con tarjetas translúcidas, fondos difuminados y colores morado, verde, naranja, azul y blanco.

## APK

- **Release firmado:** descárgalo desde https://github.com/ALEXCAT12/despierta/releases/latest (asset `Despierta-release-v1.0.0.apk`). Es el recomendado.
- **Debug:** `app/build/outputs/apk/debug/app-debug.apk`, firmado con el certificado debug estándar de Android.

## Instalación

1. Pasa el APK al móvil y ábrelo (hay que permitir "Instalar aplicaciones desconocidas").
2. Abre **Despierta**.
3. En la tarjeta **Permisos**, pulsa **Activar** en:
   - **Accesibilidad**: imprescindible; detecta cuándo se abre TikTok/Instagram.
   - **Mostrar sobre otras apps**: imprescindible; es la ventana del reto. Si la concedes después de instalar, vuelve a abrir la app.
   - **Notificaciones** (Android 13+): para el aviso permanente.
   - **Sin optimización de batería**: recomendado para que el servicio no se detenga.
4. Ajusta el horario, las apps y la dificultad/cantidad de problemas en la pantalla principal.
5. Deja el interruptor **Bloqueo por horario** activado.

Si tienes el móvil conectado por USB con depuración activada, también puedes instalarlo con:

```bash
~/AndroidDev/sdk/platform-tools/adb install -r ~/Downloads/Despierta.apk
```

## Diagnóstico

En la pantalla principal, pulsa **Abrir diagnóstico** (dentro de la tarjeta Permisos). Ahí puedes elegir el **método de detección**:

- **Accesibilidad**: más inmediato, pero los bancos como Nu pueden bloquear el ingreso al detectarlo.
- **Estadísticas de uso** (recomendado si usas banca): no activa el servicio de accesibilidad; detecta la app enForeground con un pequeño retraso. Necesita el permiso especial **Acceso a datos de uso**.

Esa pantalla:

- comprueba que el servicio de accesibilidad esté realmente conectado, no solo marcado como activo;
- verifica superposición, notificaciones y optimización de batería;
- dibuja un **cuadro rojo de prueba** durante 2,5 s para confirmar que el reto puede aparecer sobre otras apps;
- permite **probar la ventana de bloqueo real** con `Probar ventana de bloqueo (y el botón Salir)`, sin cambiar tu horario;
- muestra ajustes concretos según la marca (Xiaomi/Redmi/POCO, Samsung, Huawei/Honor, OPPO/realme/OnePlus, vivo/iQOO, Pixel).

## Capturas

Pantalla principal (permisos, horario y apps):

![Pantalla principal](docs/screenshots/pantalla-principal.png)

Ventana de bloqueo con el reto matemático y el botón para salir al inicio:

![Reto matemático](docs/screenshots/reto-matematico.png)

Pantalla de diagnóstico (permisos reales, prueba de superposición y consejos por marca):

![Diagnóstico](docs/screenshots/diagnostico.png)

## Dificultades

- **Fácil**: sumas y restas pequeñas.
- **Media**: tablas, divisiones exactas y mezclas.
- **Difícil**: operaciones combinadas.
- **Experto**: multiplicaciones de dos cifras, cuadrados, paréntesis y divisiones grandes.
- **Maestro**: expresiones de varios pasos, diferencia de cuadrados y productos triples.

También eliges la cantidad de problemas (1–10). Todos tienen respuesta entera y no negativa; hay tests automáticos que lo verifican.

## Cómo funciona

- Un **servicio de accesibilidad** detecta el cambio de ventana y, si la app abierta está en la lista y estás dentro del horario, vuelve al escritorio y muestra directamente una **ventana de bloqueo** con el reto. Se dibuja como overlay porque Android/HyperOS bloquea abrir Activities desde segundo plano.
- El reto genera problemas nuevos (sumas/restas, tablas, divisiones exactas u operaciones combinadas, según dificultad). Puedes salir con el botón **Salir al inicio** o con Atrás; las apps siguen bloqueadas hasta que resuelvas el reto o llegue la hora de fin.
- Al resolverlos, las apps quedan desbloqueadas **hasta la hora de fin** de la ventana configurada; al llegar esa hora vuelven a bloquearse al día siguiente.
- Un **servicio en primer plano** muestra el estado y se reinicia al encender el móvil. Si al arrancar falta algún permiso de la app, aparece una notificación avisándote.

## Compilar

Necesitas JDK 17 y Android SDK 35 (el wrapper descarga Gradle 8.7 automáticamente). Con el SDK configurado en `local.properties` o en `ANDROID_HOME`:

```bash
export JAVA_HOME=/ruta/a/jdk-17
cd Despierta
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`. También puedes abrir el proyecto directamente en Android Studio.

## Firmado y licencia

El APK de release publicado en GitHub está firmado con una clave propia. El keystore **no está en el repositorio**; si quieres generar tu propio release:

```bash
keytool -genkeypair -v -keystore mi-clave.jks -alias despierta \
  -keyalg RSA -keysize 2048 -validity 10000
```

Crea un archivo `keystore.properties` en la raíz (ignorado por Git):

```properties
storeFile=/ruta/absoluta/mi-clave.jks
storePassword=...
keyAlias=despierta
keyPassword=...
```

Y compila con `./gradlew assembleRelease`. El APK queda en `app/build/outputs/apk/release/app-release.apk`.

Licencia: **GPL-3.0 only** para scripts/escritorio y **AGPL-3.0 only** para el codigo Android. Consulta `LICENSE`, `LICENSE-GPL-3.0.txt` y `LICENSE-AGPL-3.0.txt`.

Los iconos usados (convertidos a `vectorDrawable`) provienen del paquete **Edge_Icons**, que acompañaba el set de assets; gracias por compartirlos.

Las tipografías **Orbitron** y **Space Grotesk** son de Google Fonts, licencia SIL Open Font License (OFL), y se incluyen en `app/src/main/res/font`.


## Limitaciones

- Sin root no es posible impedir que alguien desactive los permisos desde Ajustes; la app pone fricción, no una barrera de seguridad.
- **Bancos (Nu, etc.)**: bloquean el ingreso si detectan un servicio de accesibilidad activo, aunque Despierta no lee la pantalla ni tiene permiso de internet. Solución: en **Diagnóstico → Método de detección** elige **Estadísticas de uso** y concede "Acceso a datos de uso"; así puedes usar Nu sin desactivar nada. El bloqueo puede aparecer con un retraso de hasta ~1 segundo.
- Los nombres de paquete por defecto son `com.zhiliaoapp.musically` (TikTok) y `com.instagram.android`. Usa **Elegir apps** para seleccionar las tuyas reales si difieren.
- Si tu ROM mata servicios en segundo plano, activa la exención de batería; el servicio de accesibilidad sigue siendo el que aplica el bloqueo.

