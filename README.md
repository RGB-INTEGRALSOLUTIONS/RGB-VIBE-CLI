# RGB VIBE CLI

**DESARROLLA · EJECUTA · EVOLUCIONA**

La interfaz de tu ecosistema: una aplicación Android que convierte el
teléfono en una consola de desarrollo asistida por un modelo de lenguaje.
El usuario describe lo que quiere en español, el modelo propone comandos
reales y la ejecución ocurre en el propio dispositivo, dentro de Termux o,
cuando la operación lo exige, con privilegios elevados a través de Shizuku.

> **Estado: PROPUESTO.** Esta es la Fase 1 del proyecto: dossier técnico,
> configuración de Gradle, integración continua, este README y la licencia.
> **No hay código de aplicación todavía.** Nada de lo descrito aquí está
> compilado ni probado en un dispositivo. El dossier
> ([docs/rgb-vibe-cli-dossier.md](docs/rgb-vibe-cli-dossier.md)) documenta
> con honestidad qué está verificado y qué no.

## Jerarquía de marca

| Nivel | Nombre |
| --- | --- |
| Propietario | **RGB INTEGRAL SOLUTIONS** |
| Aplicación | **RGB VIBE CLI** |
| Sello | *Powered by THE VAN CARTIER AUTHORITY* |

RGB VIBE CLI **nunca** lleva el prefijo VVC. VVC pertenece a The Van Cartier
Authority como marca de investigación; RGB Integral Solutions es la marca
comercial que la monetiza. El único vínculo visible es el sello discreto
«Powered by THE VAN CARTIER AUTHORITY».

## Qué hace el MVP

1. **Chat con el modelo cognitivo.** El usuario escribe en español; el
   modelo responde en español y, cuando procede, propone comandos.
2. **Catálogo de herramientas en JSON.** Cada herramienta (Git, Gemini CLI,
   Nmap…) se describe con su comando, sus argumentos por defecto, su nivel
   de riesgo (`LECTURA`, `RED`, `ESCRITURA`, `PRIVILEGIADO`) y si requiere
   Shizuku. Añadir una herramienta es editar el JSON, no recompilar.
3. **Ejecución en Termux.** Los comandos se ejecutan en Termux con el
   intent `RUN_COMMAND` y captura de resultado en segundo plano
   (`stdout`/`stderr` por separado, truncados a 100 KB combinados).
4. **Elevación por Shizuku.** Las operaciones privilegiadas solo se ejecutan
   con Shizuku instalado, en ejecución y autorizado; si no lo está, la
   interfaz lo indica y deshabilita la opción.
5. **Historial y auditoría.** Cada ejecución guarda el comando, la salida,
   el código de salida y el momento, en el almacenamiento local.

## Qué no hace

- No instala ni descarga herramientas por sí mismo.
- No ejecuta comandos privilegiados sin Shizuku autorizado.
- No envía datos a ningún servidor de RGB ni de terceros.
- No incluye cuentas, inicio de sesión ni sincronización en la nube.
- **Sin telemetría.** No hay Firebase, ni analítica, ni telemetría de
  ningún tipo.

## Estructura del repositorio

```text
rgb-vibe-cli/
├── README.md
├── LICENSE                         # MIT
├── build.gradle.kts                # Plugins del proyecto
├── settings.gradle.kts             # Repositorios y módulo :app
├── gradle/
│   ├── libs.versions.toml          # Catálogo de versiones
│   └── wrapper/
│       └── gradle-wrapper.properties   # Gradle 9.6.0
├── app/
│   └── build.gradle.kts            # Módulo :app
├── docs/
│   └── rgb-vibe-cli-dossier.md     # Dossier técnico ejecutivo
└── .github/
    └── workflows/
        └── android-ci.yml          # CI: assembleDebug + APK como artefacto
```

## Compilar sin Android Studio

No hace falta Android Studio. Hace falta un JDK 17 y las herramientas de
línea de comandos del SDK de Android.

### 1. Instalar el JDK 17

```sh
# Debian / Ubuntu
sudo apt install openjdk-17-jdk
java -version   # debe mostrar 17
```

### 2. Instalar el SDK de Android (herramientas de línea de comandos)

```sh
mkdir -p ~/Android/sdk/cmdline-tools
cd ~/Android/sdk/cmdline-tools
# Descargar commandlinetools-linux-*.zip desde
# https://developer.android.com/studio#command-line-tools-only
unzip commandlinetools-linux-*.zip
mv cmdline-tools latest
export ANDROID_HOME=~/Android/sdk
export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
yes | sdkmanager --licenses
```

### 3. Generar el wrapper de Gradle

> **Importante.** Este repositorio **no incluye** `gradlew`, `gradlew.bat`
> ni `gradle-wrapper.jar`, de forma deliberada: la máquina que redactó la
> Fase 1 no tiene Java ni Gradle instalados, y `gradle-wrapper.jar` es un
> binario que no se puede redactar a mano (y nunca se debe falsificar con
> un script escrito a mano). El wrapper se genera localmente con el Gradle
> instalado en el sistema:

```sh
# Instalar Gradle 9.6.0 en el sistema (o usar el de la distribución)
gradle --version   # debe mostrar 9.6.0
gradle wrapper --gradle-version 9.6.0
```

Esto crea `gradlew`, `gradlew.bat` y `gradle/wrapper/gradle-wrapper.jar`.
A partir de ahí, los comandos habituales usan `./gradlew`.

### 4. Compilar

```sh
./gradlew assembleDebug
# El APK queda en app/build/outputs/apk/debug/app-debug.apk
```

Versiones fijadas: AGP 9.5.3, Gradle 9.6.0, Kotlin 2.4.21, Compose BOM
2025.05.00, `minSdk` 26, `targetSdk` 35, `compileSdk` 35. Los motivos de
cada versión están en la matriz de configuración del dossier
([§8](docs/rgb-vibe-cli-dossier.md#8-matriz-de-configuración-de-compilación)).

## GitHub Actions

Cada push y cada pull request (a cualquier rama) ejecuta
`.github/workflows/android-ci.yml`: instala el JDK 17 (Temurin) y el SDK
de Android, compila con `gradle assembleDebug --stacktrace` y sube el APK
de depuración como artefacto (`rgb-vibe-cli-debug-apk`).

Como el repositorio no incluye el wrapper, el flujo usa el comando
`gradle` instalado por `gradle/actions/setup-gradle`, no `./gradlew`.
Cuando el wrapper se genere y se suba al repositorio, el flujo podrá
cambiar a `./gradlew assembleDebug`.

## Configuración de Termux y Shizuku (resumen)

El detalle completo está en el dossier
([§4](docs/rgb-vibe-cli-dossier.md#4-requisitos-previos-de-termux) y
[§5](docs/rgb-vibe-cli-dossier.md#5-comportamiento-de-shizuku)). Resumen:

**Termux**

1. Instalar Termux desde F-Droid.
2. En `~/.termux/termux.properties`, poner `allow-external-apps=true` y
   ejecutar `termux-reload-settings`.
3. Conceder el permiso `com.termux.permission.RUN_COMMAND` en Ajustes →
   Aplicaciones → RGB VIBE CLI → Permisos → Permisos adicionales.
4. Instalar dentro de Termux las herramientas del catálogo
   (`pkg install git nmap`…).
5. Se requiere Termux ≥ 0.109 para recibir la salida de los comandos.

**Shizuku** (solo para herramientas privilegiadas)

1. Instalar la aplicación Shizuku e iniciarla (por ADB, root o método
   inalámbrico).
2. Autorizar a RGB VIBE CLI dentro de la aplicación Shizuku.
3. La aplicación detecta los cinco estados (no instalado, instalado sin
   ejecutar, en ejecución sin permiso, listo, permiso denegado
   permanentemente) y muestra en cada caso qué hacer.

## Licencia

MIT — Copyright (c) 2026 RGB Integral Solutions. Ver [LICENSE](LICENSE).

---

*RGB VIBE CLI — DESARROLLA · EJECUTA · EVOLUCIONA*
*Powered by THE VAN CARTIER AUTHORITY*
