# RGB VIBE CLI — Dossier técnico ejecutivo

**Propietario:** RGB Integral Solutions
**Aplicación:** RGB VIBE CLI
**Lema:** DESARROLLA · EJECUTA · EVOLUCIONA
**Sello:** Powered by THE VAN CARTIER AUTHORITY
**Estado:** PROPUESTO — Fase 1 (dossier, Gradle, CI, README, LICENSE). No hay código de aplicación todavía.
**Versión:** 0.1.0 (`versionCode` 1)
**Plataforma:** Android nativo, Kotlin + Jetpack Compose
**Paquete:** `com.rgbintegral.vibecli`
**SDK:** `minSdk` 26 · `targetSdk` 35 · `compileSdk` 35
**Licencia:** MIT — Copyright (c) 2026 RGB Integral Solutions
**Fecha del dossier:** 2026-12-02

> Regla de marca: RGB VIBE CLI nunca lleva el prefijo VVC. VVC pertenece a
> The Van Cartier Authority como marca de investigación; RGB Integral Solutions
> es la marca comercial que la monetiza. El único vínculo visible es el sello
> discreto «Powered by THE VAN CARTIER AUTHORITY».

---

## 1. Qué es RGB VIBE CLI

RGB VIBE CLI es la interfaz del ecosistema RGB: una aplicación Android que
convierte el teléfono en una consola de desarrollo asistida por un modelo de
lenguaje (LLM). El usuario describe lo que quiere en lenguaje natural, el
modelo cognitivo propone o ejecuta comandos reales de herramientas de
desarrollo, y la ejecución ocurre en el propio dispositivo, dentro de Termux
o, cuando la operación lo exige, con privilegios elevados a través de Shizuku.

Principios rectores:

- **Potencia por dentro, calma por fuera.** Interfaz sencilla en español
  (es-419), sin pantallas congestionadas; la complejidad vive en el backend
  y se muestra solo bajo demanda.
- **Local primero.** El endpoint del LLM lo configura el usuario y suele ser
  un Ollama local o en LAN (`http://...`); nada se envía a ningún servicio
  sin que el usuario lo configure.
- **Sin telemetría.** No hay Firebase, ni analítica, ni telemetría de ningún
  tipo. Lo que ocurre en el dispositivo se queda en el dispositivo.
- **Evidencia antes de modificar.** Cada comando que se ejecuta se registra
  con su salida; nada se ejecuta sin propósito, límite y trazabilidad.

### 1.1 Qué hace el MVP

1. **Chat con el modelo cognitivo.** El usuario escribe en español; el
   modelo responde en español y, cuando procede, propone comandos.
2. **Catálogo de herramientas en JSON.** Un catálogo versionado
   (`herramientas.json`) describe cada herramienta disponible: su comando,
   sus argumentos por defecto, su nivel de riesgo y si requiere Shizuku.
   El catálogo es datos, no código: añadir una herramienta no exige
   recompilar.
3. **Ejecución en Termux.** Los comandos se ejecutan en Termux mediante el
   intent `RUN_COMMAND`, con captura de resultado en segundo plano.
4. **Elevación por Shizuku.** Las operaciones privilegiadas (por ejemplo,
   ciertos escaneos de red) se ejecutan con Shizuku cuando está disponible
   y autorizado; si no lo está, la interfaz lo indica y deshabilita la
   opción, nunca falla en silencio.
5. **Historial y auditoría.** Cada ejecución guarda el comando, la salida
   (truncada a 100 KB combinados, ver §4), el código de salida y el
   momento, en el almacenamiento local de la aplicación.

### 1.2 Qué NO hace el MVP

- No instala ni descarga herramientas por sí mismo.
- No ejecuta comandos privilegiados sin Shizuku autorizado.
- No envía datos a ningún servidor de RGB ni de terceros.
- No incluye cuentas, inicio de sesión ni sincronización en la nube.

---

## 2. Arquitectura

### 2.1 Vista general

La aplicación se organiza en cinco capas. Cada capa tiene una única
responsabilidad y solo se comunica con la capa inmediata inferior.

| Capa | Responsabilidad |
| --- | --- |
| **UI (Compose)** | Pantallas en Jetpack Compose + Material 3. Muestra el chat, el catálogo de herramientas, el estado de Termux/Shizuku y el historial. No contiene lógica de ejecución. |
| **ViewModel / Estado** | `StateFlow` por pantalla. Recibe intenciones de la UI, orquesta a la capa cognitiva y a la de ejecución, y expone el estado. Es la única capa que conoce a las dos inferiores. |
| **Capa cognitiva (LLM)** | Cliente HTTP (OkHttp) contra un endpoint configurable por el usuario (por defecto, un Ollama local/LAN). Convierte lenguaje natural en propuestas de comando y resume salidas. Nunca ejecuta nada por sí misma. |
| **Ejecución (Termux / Shizuku)** | Envía comandos a Termux por `RUN_COMMAND` y recibe resultados por `BroadcastReceiver`; ejecuta comandos privilegiados por la API de Shizuku cuando está lista. Es la única capa que toca procesos del sistema. |
| **Datos locales** | Catálogo de herramientas (JSON en `assets/`), historial de ejecuciones y configuración (endpoint del LLM, permisos) en almacenamiento local de la aplicación. |

### 2.2 Responsabilidades por capa (detalle)

**UI — `ui/`**

- Pantalla principal: chat, campo de texto, botón de envío.
- Pantalla de herramientas: lista del catálogo con nivel de riesgo visible.
- Pantalla de estado: Termux (instalado / permiso concedido / no
  configurado) y Shizuku (ver matriz en §5).
- Pantalla de historial: ejecuciones pasadas con salida y código de salida.
- Todo el texto visible al usuario está en español (es-419).

**ViewModel — `ui/*ViewModel.kt`**

- Mantiene el estado de cada pantalla en `StateFlow` inmutables.
- Valida la intención del usuario antes de pasarla a la capa cognitiva
  (por ejemplo, rechaza texto vacío).
- Pide confirmación explícita al usuario antes de ejecutar cualquier
  comando de nivel `ESCRITURA` o `PRIVILEGIADO` (ver §7).
- Aplica el truncado de salida a 100 KB combinados antes de guardarla.

**Capa cognitiva — `cognitiva/`**

- `LlmClient`: cliente OkHttp con `connectTimeout` y `readTimeout`
  configurables; el endpoint base lo define el usuario en Ajustes.
- `PromptBuilder`: construye el prompt del sistema con el catálogo de
  herramientas disponible y el nivel de riesgo permitido.
- `RespuestaParser`: extrae de la respuesta del modelo la propuesta de
  comando (herramienta + argumentos) o la respuesta en texto libre.
- La capa cognitiva no conoce Termux ni Shizuku: solo devuelve
  «herramienta X con argumentos Y» o texto.

**Ejecución — `ejecucion/`**

- `TermuxRunner`: construye el intent `RUN_COMMAND` con las constantes
  de `TermuxConstants` (paquete `com.termux:termux-shared`, nunca literales
  hardcodeados — ver §9), lo envía y registra el `BroadcastReceiver`
  `TermuxResultReceiver` que recibe el resultado.
- `ShizukuRunner`: comprueba el estado de Shizuku (ver §5) y ejecuta el
  comando privilegiado solo en estado `READY`.
- `Ejecutor`: decide la ruta (Termux directo o Shizuku) según
  `requiereShizuku` del catálogo y el estado actual; si la ruta no está
  disponible, devuelve un error explícito que la UI muestra.

**Datos — `datos/`**

- `CatalogoHerramientas`: carga y valida `herramientas.json` contra el
  esquema de §7. Un catálogo inválido se rechaza completo, nunca se carga
  a medias.
- `HistorialRepository`: persiste ejecuciones (comando, salida truncada,
  código de salida, fecha/hora) en almacenamiento local.
- `ConfigRepository`: guarda el endpoint del LLM y las preferencias del
  usuario. No guarda credenciales de ningún tipo.

### 2.3 Diagrama de flujo

El flujo completo, ida y vuelta, de una ejecución:

```mermaid
flowchart TD
    U["Usuario<br/>(escribe en español)"]
    UI["UI Compose<br/>Chat + confirmación"]
    VM["ViewModel<br/>valida intención"]
    LLM["Capa cognitiva<br/>OkHttp → endpoint LLM<br/>(Ollama local/LAN)"]
    CAT["Catálogo JSON<br/>herramientas + riesgo"]
    EX["Ejecutor<br/>decide ruta"]
    T["TermuxRunner<br/>intent RUN_COMMAND"]
    S["ShizukuRunner<br/>solo si requiereShizuku"]
    TR["Termux<br/>ejecuta el comando"]
    SH["Shizuku<br/>ejecuta con privilegios"]
    RX["TermuxResultReceiver<br/>BroadcastReceiver"]
    OUT["Salida<br/>stdout / stderr<br/>+ código de salida"]
    HIST["Historial local<br/>salida truncada a 100 KB"]
    RES["UI muestra resumen<br/>stdout/stderr"]

    U --> UI
    UI --> VM
    VM --> LLM
    LLM --> CAT
    CAT --> VM
    VM -->|"confirmación del usuario<br/>si riesgo >= ESCRITURA"| UI
    UI -->|"confirmado"| EX
    EX -->|"requiereShizuku = false"| T
    EX -->|"requiereShizuku = true<br/>y Shizuku READY"| S
    T --> TR
    S --> SH
    TR --> RX
    SH --> RX
    RX --> OUT
    OUT -->|"segundo plano: stdout y stderr<br/>por separado; primer plano:<br/>transcripción combinada,<br/>stderr = null"| HIST
    OUT --> RES
    RES --> U
```

Notas del diagrama:

- La **ida** es: UI → ViewModel → capa cognitiva → catálogo → confirmación
  del usuario (solo para `ESCRITURA` y `PRIVILEGIADO`) → Ejecutor →
  Termux o Shizuku.
- La **vuelta** es: Termux/Shizuku → `TermuxResultReceiver` → salida
  (`stdout`, `stderr`, código de salida) → historial local (truncado) y
  resumen en la UI.
- El modelo cognitivo nunca ejecuta: solo propone. El Ejecutor nunca
  decide por sí solo qué comando ejecutar: solo decide la ruta.
- Si Shizuku no está en estado `READY`, la rama privilegiada no existe:
  el Ejecutor devuelve un error y la UI muestra el estado real (§5).

---

## 3. Modelo de ejecución

### 3.1 Ejecución normal (Termux)

1. El `Ejecutor` recibe una herramienta del catálogo y sus argumentos.
2. `TermuxRunner` construye el intent `RUN_COMMAND` de Termux usando las
   constantes de `TermuxConstants` de `com.termux:termux-shared` (nombres
   de extras, acciones y códigos de resultado). No se escribe ningún
   literal de intent a mano.
3. El intent se envía a Termux. La ejecución ocurre en segundo plano
   (ver §4) salvo que el usuario pida explícitamente la sesión en primer
   plano.
4. Termux responde con un broadcast que recibe `TermuxResultReceiver`
   (registrado en el manifiesto, `exported=false`, acción propia
   `com.rgbintegral.vibecli.ACTION_TERMUX_RESULT`).
5. El receptor extrae `stdout`, `stderr` y el código de salida del bundle
   de resultado, aplica el truncado de 100 KB combinados y lo entrega al
   `ViewModel`, que lo guarda en el historial y lo muestra.

### 3.2 Ejecución privilegiada (Shizuku)

1. Solo se ofrece para herramientas con `requiereShizuku = true`.
2. `ShizukuRunner` comprueba el estado actual (ver matriz en §5).
3. Solo en estado `READY` se ejecuta el comando por la API de Shizuku.
4. El resultado vuelve por el mismo camino que la ejecución normal
   (receptor → historial → UI), con el mismo truncado.

### 3.3 Qué nunca ocurre

- Un comando no se ejecuta sin que el usuario lo haya visto y, si su
  nivel de riesgo es `ESCRITURA` o `PRIVILEGIADO`, sin que lo haya
  confirmado explícitamente.
- Un comando de `nivelRiesgo` `PRIVILEGIADO` no se ejecuta por Termux
  directo: exige Shizuku en estado `READY`.
- La aplicación no ejecuta nada en segundo plano sin un comando previo
  del usuario: no hay trabajos programados ni servicios persistentes.

---

## 4. Requisitos previos de Termux

La ejecución depende de la aplicación Termux instalada en el mismo
dispositivo y correctamente configurada. Si falta cualquiera de estos
requisitos, la UI muestra el estado y el paso que falta; nunca se finge
que la ejecución funcionará.

### 4.1 Configuración de Termux

1. **Instalar Termux** desde F-Droid (la variante de Google Play está
   desactualizada y no se recomienda).
2. **Habilitar aplicaciones externas.** En Termux, editar (o crear)
   `~/.termux/termux.properties` y poner:

   ```properties
   allow-external-apps=true
   ```

   Después, aplicar el cambio con:

   ```sh
   termux-reload-settings
   ```

   Sin `allow-external-apps=true`, Termux ignora los intents
   `RUN_COMMAND` de otras aplicaciones y la ejecución falla en silencio.
3. **Instalar las herramientas** que el catálogo necesite dentro de
   Termux (por ejemplo `pkg install git nmap`). RGB VIBE CLI no instala
   paquetes: si la herramienta no existe en Termux, el comando falla y
   la UI muestra el `stderr` con el error «command not found».

### 4.2 Permiso RUN_COMMAND

Termux expone el permiso personalizado
`com.termux.permission.RUN_COMMAND`. Es un permiso de firma especial que
**no se concede con el diálogo normal de permisos de Android**: el
usuario debe concederlo manualmente en:

> Ajustes → Aplicaciones → RGB VIBE CLI → Permisos → Permisos adicionales
> → `com.termux.permission.RUN_COMMAND` → Permitir

(App Info → Permissions → Additional Permissions en inglés.)

La aplicación detecta si el permiso está concedido con
`Context.checkSelfPermission("com.termux.permission.RUN_COMMAND")` y, si
no lo está, la pantalla de estado muestra el paso exacto para concederlo.

### 4.3 Visibilidad de paquetes (`<queries>`)

Desde Android 11 (API 30), una aplicación no puede ver qué otras
aplicaciones están instaladas salvo que lo declare. RGB VIBE CLI declara
en el manifiesto un elemento `<queries>` con el paquete `com.termux`
(ver §6), de modo que puede comprobar si Termux está instalado antes de
intentar ejecutar nada.

### 4.4 Captura de resultados: Termux ≥ 0.109

La captura del resultado (salida y código de salida) por broadcast
requiere **Termux 0.109 o superior**. Con versiones anteriores, el
comando se ejecuta pero la aplicación nunca recibe la salida: el usuario
vería «ejecutado» sin resultado. Por eso la pantalla de estado muestra
la versión de Termux instalada cuando puede leerla, y advierte si es
anterior a 0.109.

### 4.5 Semántica de resultados: segundo plano vs. primer plano

Termux distingue dos modos de ejecución, y el contenido del resultado
cambia entre ellos:

| Modo | `stdout` | `stderr` | Código de salida |
| --- | --- | --- | --- |
| **Segundo plano** (por defecto) | Salida estándar del comando | Salida de error del comando | Código de salida real del proceso |
| **Primer plano** (sesión visible en Termux) | Transcripción combinada de la sesión (salida estándar + error mezclados, tal como se vieron en pantalla) | `null` (no hay flujo de error separado) | Código de salida real del proceso |

Consecuencias para la aplicación:

- El MVP ejecuta **siempre en segundo plano**, para que `stdout` y
  `stderr` lleguen separados y la UI pueda mostrarlos por separado.
- Si alguna vez se añade el modo en primer plano, la UI debe mostrar la
  transcripción como un único bloque y no inventar un `stderr` que no
  existe: `stderr` es `null`, no una cadena vacía.
- El código de salida es el criterio de éxito o fracaso; una salida
  vacía con código `0` es éxito, y una salida con texto con código
  distinto de `0` es fracaso.

### 4.6 Truncado de salida: 100 KB combinados

La salida de un comando puede ser enorme (por ejemplo, un `nmap` amplio
o un `git log` sin límite). Para no agotar la memoria ni el
almacenamiento local:

- La salida combinada (`stdout` + `stderr`) se trunca a **100 KB** en
  total, no 100 KB por flujo.
- El truncado conserva el principio de la salida y añade al final una
  línea explícita, por ejemplo: `… [salida truncada a 100 KB]`.
- El truncado se aplica antes de guardar en el historial y antes de
  mostrar en la UI, de forma que lo guardado y lo mostrado coinciden.
- El truncado no altera el código de salida: un comando truncado sigue
  informando su código real.

### 4.7 Límites de tamaño del intent

Los intents de Android tienen un límite de tamaño de transacción del
Binder (alrededor de 1 MB, en la práctica menos, y compartido con el
resto de la transacción). Por eso:

- El comando y sus argumentos deben ser cortos: el catálogo define
  `argumentosPorDefecto` breves y la capa cognitiva no debe generar
  líneas de comando gigantescas.
- El resultado vuelve por un broadcast separado, no dentro del intent de
  envío, así que la salida grande no choca con el límite del intent de
  ida; el límite que sí aplica a la vuelta es el truncado de 100 KB
  (§4.6).
- Si un comando supera el límite del intent, el envío falla con
  `TransactionTooLargeException`: el `Ejecutor` lo captura y la UI
  muestra «comando demasiado largo», nunca un cierre inesperado.

---

## 5. Comportamiento de Shizuku

Shizuku es un servicio que permite a aplicaciones normales usar APIs del
sistema con privilegios elevados, sin root. RGB VIBE CLI lo usa solo para
las herramientas del catálogo con `requiereShizuku = true`. El usuario
debe tener instalada la aplicación Shizuku y haber autorizado a RGB VIBE
CLI en ella.

### 5.1 Matriz de estados

| Estado | Cómo se detecta | Qué hace la UI |
| --- | --- | --- |
| **NO INSTALADO** | El paquete `moe.shizuku.privileged.api` no está presente (declarado en `<queries>`, ver §6). `Shizuku.pingBinder()` devuelve `false` y no hay paquete que instalar. | Muestra «Shizuku no está instalado» con un botón que abre la página de Shizuku en F-Droid / Google Play. Las herramientas que requieren Shizuku aparecen deshabilitadas, con el motivo visible. |
| **INSTALADO, NO EN EJECUCIÓN** | El paquete está presente pero `Shizuku.pingBinder()` devuelve `false`: el servicio no está corriendo (no se inició tras el arranque, o se detuvo). | Muestra «Shizuku instalado pero no está en ejecución» con el botón «Abrir Shizuku» para que el usuario lo inicie (por ADB, por root o por el método inalámbrico, según su dispositivo). Las herramientas privilegiadas siguen deshabilitadas. |
| **EN EJECUCIÓN, SIN PERMISO** | `Shizuku.pingBinder()` devuelve `true` pero `Shizuku.checkSelfPermission()` devuelve un valor distinto de `PackageManager.PERMISSION_GRANTED`. La autorización aún no se ha concedido o está pendiente. | Muestra «Shizuku en ejecución, falta autorizar RGB VIBE CLI» con el botón «Solicitar autorización», que llama a `Shizuku.requestPermission()`. Las herramientas privilegiadas siguen deshabilitadas hasta que el permiso se conceda. |
| **LISTO (READY)** | `Shizuku.pingBinder()` es `true` y `Shizuku.checkSelfPermission()` es `PERMISSION_GRANTED`. | Muestra «Shizuku listo». Las herramientas con `requiereShizuku = true` se habilitan. La ejecución privilegiada está disponible, siempre con confirmación previa del usuario. |
| **PERMISO DENEGADO PERMANENTEMENTE** | El usuario denegó la autorización y marcó no volver a preguntar, o la revocó en la aplicación Shizuku; `requestPermission()` ya no muestra diálogo y `checkSelfPermission()` sigue sin conceder el permiso. | Muestra «Autorización denegada. Revócala o concédela en la app Shizuku» con el botón «Abrir Shizuku» para que el usuario lo corrija allí. La UI no reintenta pedir el permiso en bucle: un solo intento por sesión y después solo el enlace a la aplicación Shizuku. Las herramientas privilegiadas permanecen deshabilitadas. |

### 5.2 Reglas de detección

- La comprobación se hace cada vez que se abre la pantalla de estado y
  antes de cada ejecución privilegiada; el estado no se cachea entre
  sesiones de la aplicación.
- La escucha de cambios de Shizuku (`Shizuku.addBinderReceivedListener`
  / `addBinderDeadListener` / `addRequestPermissionResultListener`) se
  registra mientras la pantalla de estado está visible y se retira al
  salir, para no mantener listeners en segundo plano.
- Si el servicio de Shizuku muere en mitad de una ejecución privilegiada
  (`BinderDead`), la ejecución se marca como fallida con el mensaje
  «El servicio Shizuku se detuvo durante la ejecución», y la UI vuelve
  al estado INSTALADO, NO EN EJECUCIÓN.

### 5.3 Qué no hace Shizuku en este MVP

- No da acceso root ni instala nada.
- No se usa para nada que Termux pueda hacer sin privilegios: solo para
  las herramientas marcadas `requiereShizuku = true`.
- No se solicita su permiso al arrancar la aplicación: solo cuando el
  usuario abre la pantalla de estado o intenta usar una herramienta
  privilegiada.

---

## 6. Requisitos del AndroidManifest

El manifiesto de la aplicación (`app/src/main/AndroidManifest.xml`, Fase
2) debe declarar lo siguiente. Se documenta aquí para que la Fase 2 no
tenga que redescubrirlo.

### 6.1 Permisos

```xml
<!-- Ejecutar comandos en Termux (permiso personalizado de Termux). -->
<uses-permission android:name="com.termux.permission.RUN_COMMAND" />

<!-- Cliente HTTP del LLM (Ollama local/LAN configurable por el usuario). -->
<uses-permission android:name="android.permission.INTERNET" />

<!-- API de Shizuku. FUENTE SECUNDARIA: este permiso no aparece en el
     README oficial de Shizuku; se documenta en guías de terceros y en
     proyectos que integran Shizuku. Verificar contra el README oficial
     de Shizuku antes de la primera compilación con Shizuku (ver §9). -->
<uses-permission android:name="moe.shizuku.manager.permission.API_V23" />
```

### 6.2 Visibilidad de paquetes (`<queries>`)

```xml
<queries>
    <!-- Comprobar si Termux está instalado y su versión. -->
    <package android:name="com.termux" />
    <!-- Comprobar si Shizuku está instalado. -->
    <package android:name="moe.shizuku.privileged.api" />
</queries>
```

Sin estos `<queries>`, en Android 11+ `PackageManager` no devuelve
información sobre Termux ni Shizuku y la detección de estados de §4 y §5
falla.

### 6.3 Proveedor de Shizuku

```xml
<provider
    android:name="rikka.shizuku.ShizukuProvider"
    android:authorities="${applicationId}.shizuku"
    android:multiprocess="false"
    android:exported="true"
    android:permission="android.permission.INTERACT_ACROSS_USERS_FULL" />
```

- `authorities` usa `${applicationId}.shizuku`, de modo que el
  proveedor pertenece a este paquete y no colisiona con otras
  aplicaciones que también integren Shizuku.
- `multiprocess="false"`: una sola instancia del proveedor.
- `exported="true"` con `INTERACT_ACROSS_USERS_FULL`: es lo que exige
  Shizuku para que el servicio pueda comunicarse con la aplicación a
  través del proveedor. Es la configuración documentada por Shizuku.

### 6.4 Receptor de resultados de Termux

```xml
<receiver
    android:name=".ejecucion.TermuxResultReceiver"
    android:exported="false">
    <intent-filter>
        <action android:name="com.rgbintegral.vibecli.ACTION_TERMUX_RESULT" />
    </intent-filter>
</receiver>
```

- `exported="false"`: solo esta aplicación puede enviar ese broadcast;
  ninguna otra aplicación puede falsificar un resultado de Termux.
- La acción es propia (`com.rgbintegral.vibecli.ACTION_TERMUX_RESULT`),
  no la acción genérica de Termux: el resultado se recibe en un canal
  que solo esta aplicación escucha.

### 6.5 Tráfico en texto claro (`usesCleartextTraffic`)

```xml
<application
    ...
    android:usesCleartextTraffic="true">
```

**Justificación.** El endpoint del LLM lo configura el usuario y
habitualmente es un Ollama local o en la LAN, servido por `http://` sin
TLS (por ejemplo `http://192.168.1.10:11434`). Si el tráfico en texto
claro estuviera prohibido, la configuración más común del MVP dejaría
de funcionar. La aplicación no envía a ningún servidor propio: el
único tráfico HTTP es el que el usuario configura explícitamente. En
una versión posterior, cuando el endpoint admita TLS, se restringirá
con una configuración de seguridad de red por dominio en lugar de este
interruptor global.

### 6.6 Lo que el manifiesto NO declara

- Ningún permiso de ubicación, contactos, cámara, micrófono ni
  almacenamiento compartido: el MVP no los necesita.
- Ningún receptor, servicio ni actividad exportada salvo el proveedor de
  Shizuku (§6.3) y la actividad principal.
- Ningún servicio de Firebase, analítica ni mensajería push.

---

## 7. Catálogo de herramientas (JSON)

El catálogo es un archivo JSON versionado que vive en `assets/` y se
carga al arrancar. Describe cada herramienta que la aplicación puede
ejecutar. Es datos, no código: añadir, quitar o cambiar una herramienta
es editar el JSON, no recompilar.

### 7.1 Esquema (exacto)

```json
{
  "version": 1,
  "herramientas": [
    {
      "id": "git",
      "nombre": "Git",
      "comando": "git",
      "descripcion": "...",
      "argumentosPorDefecto": [],
      "requiereShizuku": false,
      "nivelRiesgo": "LECTURA",
      "ejemplos": ["git status"]
    }
  ]
}
```

| Campo | Tipo | Reglas |
| --- | --- | --- |
| `version` | entero | Versión del esquema del catálogo. La aplicación solo acepta la versión que conoce; un `version` distinto rechaza el catálogo completo. |
| `herramientas` | lista | Lista de herramientas. No puede estar vacía. |
| `id` | cadena | Identificador único, en minúsculas, sin espacios (por ejemplo `git`, `gemini-cli`, `nmap`). Dos herramientas no pueden compartir `id`. |
| `nombre` | cadena | Nombre visible en la UI, en español. |
| `comando` | cadena | Nombre del ejecutable tal como existe en Termux (por ejemplo `git`). No se permiten rutas absolutas ni `;`, `&&`, `|` ni redirecciones dentro de `comando`. |
| `descripcion` | cadena | Descripción en español de lo que hace la herramienta. |
| `argumentosPorDefecto` | lista de cadenas | Argumentos que se usan cuando el usuario no indica otros. Puede ser vacía. |
| `requiereShizuku` | booleano | `true` si la herramienta necesita privilegios de Shizuku; `false` en caso contrario. |
| `nivelRiesgo` | cadena | Uno de `LECTURA`, `RED`, `ESCRITURA`, `PRIVILEGIADO`. Ver §7.2. |
| `ejemplos` | lista de cadenas | Ejemplos de comandos completos, en español de interfaz, que la UI muestra como sugerencias. |

### 7.2 Niveles de riesgo

| Nivel | Significado | Confirmación del usuario | Ejemplos |
| --- | --- | --- | --- |
| `LECTURA` | Solo lee información del dispositivo o del repositorio. No modifica nada ni sale a la red salvo para leer. | No se exige confirmación (se muestra el comando antes de ejecutarlo). | `git status`, `git log` |
| `RED` | Realiza tráfico de red: consultas, escaneos o descargas de información. No modifica el dispositivo. | Se muestra el comando y el destino antes de ejecutar. | `nmap -sn 192.168.1.0/24`, `curl` |
| `ESCRITURA` | Modifica archivos, repositorios o configuración del dispositivo. | Confirmación explícita obligatoria antes de ejecutar. | `git commit`, `git push` |
| `PRIVILEGIADO` | Requiere privilegios elevados (Shizuku). | Confirmación explícita obligatoria; además exige Shizuku en estado `READY`. | `nmap -sS` (escaneo SYN) |

Reglas:

- El nivel de riesgo de una herramienta es el de su uso más peligroso
  dentro de lo que el catálogo permite; ante la duda, se sube un nivel,
  nunca se baja.
- `PRIVILEGIADO` implica siempre `requiereShizuku = true`. Un catálogo
  que marque `PRIVILEGIADO` con `requiereShizuku = false` es inválido y
  se rechaza completo.
- La capa cognitiva solo puede proponer herramientas que existen en el
  catálogo y solo con argumentos que no contengan `;`, `&&`, `||`, `|`,
  `>` ni `$()`: la concatenación de comandos está prohibida.

### 7.3 Ejemplos trabajados

#### `gemini-cli` — interfaz de línea de comandos de Gemini

```json
{
  "id": "gemini-cli",
  "nombre": "Gemini CLI",
  "comando": "gemini",
  "descripcion": "Interfaz de línea de comandos de Gemini para generar y revisar código desde Termux. Requiere haber iniciado sesión con `gemini` al menos una vez dentro de Termux.",
  "argumentosPorDefecto": ["--help"],
  "requiereShizuku": false,
  "nivelRiesgo": "RED",
  "ejemplos": [
    "gemini --help",
    "gemini -p \"explica este repositorio\"",
    "gemini -p \"escribe una función que lea un archivo CSV\""
  ]
}
```

Nivel `RED` porque cada invocación con `-p` envía el prompt a los
servidores de Gemini. La UI muestra esa advertencia antes de ejecutar.

#### `git` — control de versiones

```json
{
  "id": "git",
  "nombre": "Git",
  "comando": "git",
  "descripcion": "Control de versiones del repositorio local. Las operaciones de lectura no modifican nada; commit y push requieren confirmación.",
  "argumentosPorDefecto": ["status"],
  "requiereShizuku": false,
  "nivelRiesgo": "LECTURA",
  "ejemplos": [
    "git status",
    "git log --oneline -10",
    "git diff --stat"
  ]
}
```

Nota: el `nivelRiesgo` del catálogo es `LECTURA` porque los ejemplos y
los argumentos por defecto son de lectura. Si el usuario pide un
`commit` o un `push`, la aplicación eleva el riesgo a `ESCRITURA` para
esa ejecución concreta y exige confirmación, aunque la herramienta sea
`LECTURA` en el catálogo.

#### `nmap` — escaneo de red

```json
{
  "id": "nmap",
  "nombre": "Nmap",
  "comando": "nmap",
  "descripcion": "Escaneo de red y descubrimiento de servicios. El descubrimiento de hosts en la LAN no requiere privilegios; el escaneo SYN sí, y se ejecuta con Shizuku.",
  "argumentosPorDefecto": ["-sn", "192.168.1.0/24"],
  "requiereShizuku": false,
  "nivelRiesgo": "RED",
  "ejemplos": [
    "nmap -sn 192.168.1.0/24",
    "nmap -sV 192.168.1.1",
    "nmap -sS 192.168.1.0/24"
  ]
}
```

Nota: el ejemplo `nmap -sS` es un escaneo SYN, que exige privilegios.
Esa ejecución concreta se trata como `PRIVILEGIADO` y requiere Shizuku
en estado `READY` (ver §5), aunque la entrada del catálogo sea `RED`.
La regla es: el riesgo efectivo es el máximo entre el del catálogo y el
de los argumentos concretos.

### 7.4 Validación del catálogo

Al arrancar, la aplicación valida el catálogo completo antes de usarlo:

1. El JSON debe ser válido y tener `version` igual a la versión del
   esquema que la aplicación conoce.
2. Cada herramienta debe tener todos los campos, con los tipos
   correctos; `nivelRiesgo` debe ser uno de los cuatro valores.
3. Los `id` no se repiten; `comando` no contiene separadores de shell.
4. `PRIVILEGIADO` exige `requiereShizuku = true`.
5. Si cualquier regla falla, el catálogo se rechaza completo y la
   aplicación muestra «Catálogo de herramientas no válido» con el motivo
   exacto. Nunca se carga un catálogo a medias.

---

## 8. Matriz de configuración de compilación

Cada versión de esta tabla tiene un motivo. Si una versión cambia, debe
cambiarse aquí con su motivo, y el cambio debe verificarse contra las
tablas oficiales antes de compilarse.

| Componente | Versión | Por qué esta versión |
| --- | --- | --- |
| Android Gradle Plugin (AGP) | **9.5.3** | Versión 9.5 estable verificada en 2026-12-02. Es la menor de la línea 9.5; subir a 9.6 cambiaría el emparejamiento de Kotlin (KGP por defecto 2.4.20) y no está probado en este proyecto. |
| Gradle | **9.6.0** | Mínimo documentado (y por defecto) para AGP 9.5: la tabla oficial de compatibilidad AGP → Gradle indica Gradle 9.6.0 para AGP 9.5. No se usa 9.9.3: es un par no probado con AGP 9.5.3. |
| Kotlin (KGP) | **2.4.21 (solo plugin de Compose)** | **Cambio respecto al plan inicial (2.2.20).** Verificado el 2026-12-02 contra kotlinlang.org y developer.android.com: KGP 2.2.20 tiene como máximo probado Gradle 8.14 y AGP 8.11.1, ambos por debajo de Gradle 9.6.0 y AGP 9.5.3; y la tabla de AGP/D8/R8 requeridos indica que Kotlin 2.2 exige AGP 7.3.1–8.10, mientras que Kotlin 2.4 exige AGP 8.5.2 en adelante. Por tanto, AGP 9.5.3 exige Kotlin ≥ 2.4, y se usa 2.4.21 (último parche de la línea 2.4). **Corrección 2026-12-02 (corrida CI #2): AGP 9.0+ trae Kotlin integrado (built-in Kotlin) y aplicar `org.jetbrains.kotlin.android` hace fallar el build («The plugin is no longer required for Kotlin support since AGP 9.0», guía oficial developer.android.com/build/migrate-to-built-in-kotlin). Ese plugin se eliminó de `app/build.gradle.kts`, del `build.gradle.kts` raíz y del catálogo; `android.kotlinOptions` se sustituyó por el bloque `kotlin { compilerOptions { jvmTarget = JvmTarget.JVM_17 } }`. La versión 2.4.21 se conserva solo como versión del plugin de Compose (`org.jetbrains.kotlin.plugin.compose`), que sí se sigue aplicando aparte. Nota: el máximo AGP probado de KGP 2.4.21 es 9.3.1, así que AGP 9.5.3 queda ligeramente fuera del rango probado; es el par más cercano disponible sin subir a Kotlin 2.5.0, que se evita deliberadamente (ver §9). |
| Kotlin | **2.5.0 NO usado** | Kotlin 2.5.0 se publicó el mismo día del dossier (2026-12-02). No se adopta una versión el día de su publicación en un proyecto que aún no ha compilado ni una vez. Se reevaluará cuando haya parches (2.5.x) y emparejamiento probado con AGP 9.5. |
| Compose BOM | **2025.05.00** | **Cambio respecto al plan inicial (2025.09.00).** Verificado el 2026-12-02: el piso de `compileSdk` de la BOM 2025.09.00 (Compose 1.9.x) es 36 — todos los proyectos de referencia que la usan compilan con `compileSdk` 36 — y este proyecto compila contra el SDK 35 por decisión propia (ver fila `compileSdk`). Se baja a la BOM 2025.05.00 (Compose 1.8.x, Material3 1.3.x), cuyo piso es 35. Consecuencia aceptada: Material3 1.3.x en lugar de 1.4.0. |
| Compose (vía BOM) | 1.8.x | Fijado por la BOM 2025.05.00. No se fija versión por artefacto: la BOM alinea `ui`, `ui-graphics`, `ui-tooling-preview` y `material3`. |
| Material3 | 1.3.x (vía BOM) | Fijado por la BOM 2025.05.00. La 1.4.0 llegaba con la BOM 2025.09.00, descartada por el piso de `compileSdk` 36. |
| material-icons-core | 1.8.x (vía BOM) | Iconos Material (`PlayArrow`, `List`, `Lock`, `Delete`, `ExpandMore`) usados en la barra de navegación y las tarjetas. Se declara explícitamente y no se confía en que llegue como dependencia transitiva: Material3 1.4.0 eliminó los iconos de su publicación, así que el uso directo debe declarar su propio artefacto. Sin versión propia: la BOM alinea su versión con el resto de Compose. |
| activity-compose | **1.11.0** | Versión indicada en el plan de la Fase 1; `ComponentActivity` + `setContent` para Compose. |
| lifecycle-runtime-compose + lifecycle-viewmodel-compose | **2.11.1** | Versiones indicadas en el plan de la Fase 1; `collectAsStateWithLifecycle` y `viewModel()` en Compose. |
| navigation-compose | **2.10.2** | Versión indicada en el plan de la Fase 1; navegación entre pantallas (chat, herramientas, estado, historial). |
| core-ktx | **1.19.1** | Última estable verificada el 2026-12-02 en developer.android.com (tabla de lanzamientos de Core; 1.20.0 solo existe como alfa). |
| OkHttp | **5.5.1** (`com.squareup.okhttp3:okhttp`) | Cliente HTTP del LLM. Con Gradle Module Metadata, Gradle selecciona automáticamente la variante Android de OkHttp 5.x; con Maven habría que declarar `okhttp-android` explícitamente. |
| Shizuku API + Provider | **13.1.5** (`dev.rikka.shizuku:api`, `dev.rikka.shizuku:provider`) | Última versión de la coordenada actual. La coordenada antigua `moe.shizuku.api` ya no existe: cualquier guía que la mencione está desactualizada. |
| termux-shared | **0.118.0** (`com.termux:termux-shared`, vía JitPack) | Ruta oficial de la wiki de Termux. Aporta `TermuxConstants`, de modo que ningún literal de extra, acción o código de resultado de intent se escribe a mano en el código. |
| JUnit | **4.13.2** | Pruebas unitarias locales (`testImplementation`). |
| JDK | **17 (Temurin)** | Requerido por AGP 9.x y Gradle 9.x; es el JDK que usa la CI. El código compila con `sourceCompatibility`/`targetCompatibility` Java 17 y `jvmTarget` 17. |
| minSdk | **26** (Android 8.0) | Cubre los dispositivos en uso del proyecto y es el mínimo que exigen las librerías actuales sin trabajo adicional de compatibilidad. |
| targetSdk / compileSdk | **35** (Android 15) | `targetSdk` 35 es la versión de comportamiento que se asume; `compileSdk` 35 es el SDK contra el que se compila. Subir a 36 obligaría a subir la BOM de Compose (ver fila de la BOM) y no aporta nada al MVP. |
| versionCode / versionName | **1 / "0.1.0"** | Primera versión del MVP. |

---

## 9. Notas de honestidad / qué no está verificado

Esta sección es parte del dossier, no un apéndice: todo lo que sigue es
cierto sobre el estado actual del proyecto, y debe leerse antes de
compilar o de prometer nada a un tercero.

1. **El proyecto no ha compilado nunca.** La Fase 1 entrega dossier,
   Gradle, CI, README y LICENSE. No hay código de aplicación, no hay
   manifiesto, no hay recursos. La primera compilación real ocurrirá
   cuando el usuario genere el wrapper y ejecute `gradle assembleDebug`
   (ver README). Cualquier afirmación de que «la aplicación funciona»
   antes de ese momento sería falsa.
2. **Permiso de Shizuku desde fuente secundaria.** El permiso
   `moe.shizuku.manager.permission.API_V23` (§6.1) **no aparece en el
   README oficial de Shizuku**. Se documenta en guías de terceros y en
   proyectos que integran Shizuku. Debe verificarse contra el README
   oficial de Shizuku (o contra el código de `ShizukuProvider`) antes de
   la primera compilación con Shizuku, y corregirse aquí si el nombre es
   distinto. Lo mismo aplica al proveedor (§6.3): su forma general está
   documentada por Shizuku, pero los atributos exactos deben
   contrastarse con la fuente oficial en la Fase 2.
3. **Claves literales del bundle de resultado de Termux.** Los nombres de
   los extras del bundle de resultado (`stdout`, `stderr`, código de
   salida, etc.) **no se escriben a mano** en el código: se resuelven a
   través de `TermuxConstants` de `com.termux:termux-shared` (0.118.0).
   La Fase 2 debe usar esas constantes y no copiar literales de guías o
   de memoria. Si `termux-shared` 0.118.0 no expone alguna constante
   necesaria, se documenta el literal exacto con su fuente antes de
   usarlo.
4. **Kotlin 2.5.0, publicado el mismo día, no se usa.** Kotlin 2.5.0 se
   publicó el 2026-12-02, el mismo día en que se redactó este dossier.
   Se usa 2.4.21 deliberadamente: una versión recién publicada no tiene
   emparejamiento probado con AGP 9.5.3 ni parches. Tampoco se usa
   Kotlin 2.2.20 (plan inicial): su rango probado termina en Gradle 8.14
   y AGP 8.11.1, por debajo de lo que usa este proyecto (ver §8).
5. **AGP 9.5.3 + KGP 2.4.21 está ligeramente fuera del rango probado.**
   El máximo AGP probado de KGP 2.4.21 es 9.3.1 (kotlinlang.org); AGP
   9.5.3 queda por encima. Es el par más cercano disponible sin adoptar
   Kotlin 2.5.0. Si la primera compilación muestra incompatibilidades
   de KGP/AGP, la primera opción es subir Kotlin a 2.5.x (con parches),
   no bajar AGP.
6. **Versiones de la BOM y de las librerías Jetpack.** Los números de
   esta matriz se verificaron por búsqueda web el 2026-12-02
   (kotlinlang.org, developer.android.com y proyectos de referencia).
   Las librerías Jetpack publican parches con frecuencia: antes de la
   primera compilación, conviene comprobar si `core-ktx`, `activity-compose`,
   `lifecycle` o `navigation-compose` tienen un parche estable nuevo y,
   si lo hay, actualizar la matriz con el motivo.
7. **Semántica de resultados de Termux.** La distinción segundo plano /
   primer plano (§4.5) y el requisito de Termux ≥ 0.109 para la captura
   de resultados (§4.4) provienen de la documentación y el comportamiento
   documentado de Termux, no de una prueba realizada en este proyecto:
   nadie ha ejecutado todavía un `RUN_COMMAND` desde esta aplicación.
   La Fase 2 debe probar los dos modos en un dispositivo real y corregir
   §4.5 si el comportamiento difiere.
8. **Sin wrapper en el repositorio.** No hay `gradlew`, `gradlew.bat` ni
   `gradle-wrapper.jar` (ver README). El wrapper lo genera el usuario
   con `gradle wrapper --gradle-version 9.6.0`. No se ha escrito ningún
   script de wrapper a mano: un wrapper falsificado es peor que no
   tenerlo.
9. **Sin telemetría, sin cuentas, sin nube.** Afirmado por diseño, no
   por auditoría: no hay código todavía que auditar. La afirmación se
   verifica en la Fase 2 revisando el manifiesto y las dependencias
   declaradas en `app/build.gradle.kts`.

---

## 10. Estructura del repositorio (Fase 1)

```text
rgb-vibe-cli/
├── README.md
├── LICENSE
├── build.gradle.kts              # Plugins del proyecto (solo alias del catálogo)
├── settings.gradle.kts           # Repositorios, nombre del proyecto, módulo :app
├── gradle/
│   ├── libs.versions.toml        # Catálogo de versiones (única fuente de versiones)
│   └── wrapper/
│       └── gradle-wrapper.properties   # Gradle 9.6.0 (sin gradlew ni .jar: ver README)
├── app/
│   └── build.gradle.kts          # Módulo :app (SDK, Compose, dependencias)
├── docs/
│   └── rgb-vibe-cli-dossier.md   # Este documento
└── .github/
    └── workflows/
        └── android-ci.yml        # CI: assembleDebug + APK como artefacto
```

La Fase 2 añadirá `app/src/main/` (manifiesto, código Kotlin, recursos en
es-419) y las pruebas. Nada de la Fase 1 se reescribe en la Fase 2: se
amplía.

---

*RGB VIBE CLI — DESARROLLA · EJECUTA · EVOLUCIONA*
*Powered by THE VAN CARTIER AUTHORITY*
