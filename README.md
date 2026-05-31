# AlkeWallet Android MVVM

Proyecto Android para el Modulo 6: Desarrollo de Aplicaciones Empresariales Android.

AlkeWallet es una billetera digital en pesos chilenos que permite registro, login, logout, saldo disponible, ingreso de dinero, transferencia entre usuarios registrados, historial de movimientos, persistencia remota en MySQL y cache local con Room.

Repositorio:

```text
https://github.com/matryx-root/AlkeWallet_Android_MVVM
```

## Tecnologias

- Android nativo con Kotlin.
- XML Layouts.
- MVVM con ViewModel y StateFlow.
- Repository pattern.
- Retrofit para consumir API REST.
- Room para base de datos local.
- Picasso para avatar/perfil.
- Corrutinas Kotlin.
- Backend local con Node.js + Express.
- MySQL como base de datos remota.
- Password almacenada como hash.
- Token de sesion.
- Token local cifrado con Android Keystore.
- Gradle Kotlin DSL.
- JUnit y pruebas Android/backend.

## Requisitos Previos

Antes de ejecutar el proyecto, instala:

1. **Git**
   - Para clonar el repositorio desde GitHub.

2. **Android Studio**
   - Incluye Android SDK, Gradle y Platform Tools.
   - Instala un SDK Android compatible desde SDK Manager.
   - Para celular fisico, activa `Opciones de desarrollador` y `Depuracion USB`.

3. **JDK 17**
   - Android Studio normalmente incluye un JDK compatible.
   - El proyecto compila usando Java/Kotlin target 17.

4. **Node.js LTS**
   - Necesario para ejecutar la API REST local.

5. **MySQL Server y MySQL Workbench**
   - MySQL guarda usuarios, cuentas, saldos, sesiones y transacciones.

## Descargar Desde GitHub

En PowerShell:

```powershell
cd "C:\Dev\New project"
git clone https://github.com/matryx-root/AlkeWallet_Android_MVVM.git
cd "C:\Dev\New project\AlkeWallet_Android_MVVM"
```

Si usas otra carpeta, abre esa misma ruta despues en Android Studio.

## Estructura Principal

```text
AlkeWallet_Android_MVVM
  app/                       Proyecto Android
  backend/                   API REST Node.js + Express
  backend/sql/               Scripts MySQL
  gradle/                    Wrapper de Gradle
  README.md                  Guia de instalacion y ejecucion
```

Capas principales de la app:

```text
Activity XML
   |
ViewModel
   |
Repository
   |
Retrofit API REST + Room local
   |
MySQL backend / cache local Android
```

## Configurar MySQL

Base de datos:

```text
alkewallet_MVVM
```

Abre MySQL Workbench y ejecuta estos scripts en orden:

```text
backend/sql/workbench_alkewallet.sql
backend/sql/create_api_user.sql
backend/sql/admin_finalize_alkewallet.sql
```

Que hace cada script:

- `workbench_alkewallet.sql`: crea la base, tablas, relaciones y datos demo.
- `create_api_user.sql`: crea el usuario local para que la API se conecte a MySQL.
- `admin_finalize_alkewallet.sql`: deja permisos finales, vista de detalle y limpieza de apoyo.

Tablas principales:

```text
moneda
usuario
wallet_usuario
wallet_cuenta
wallet_transaccion
wallet_sesion
```

Relaciones principales:

```text
usuario 1:1 wallet_usuario
wallet_usuario 1:1 wallet_cuenta
wallet_cuenta 1:N wallet_transaccion
usuario 1:N wallet_sesion
moneda 1:N wallet_cuenta / wallet_transaccion
```

## Configurar Backend

En PowerShell:

```powershell
cd "C:\Dev\New project\AlkeWallet_Android_MVVM\backend"
npm install
copy .env.example .env
npm start
```

La API queda disponible en:

```text
http://127.0.0.1:3000/api
```

Verificar API:

```text
http://127.0.0.1:3000/api/health
```

Respuesta esperada:

```json
{"ok":true,"database":"alkewallet_MVVM"}
```

Si MySQL esta en modo manual, inicia el servicio antes de levantar el backend.

## Ejecutar En Android Studio

1. Abre Android Studio.
2. Selecciona **Open**.
3. Abre la carpeta:

```text
C:\Dev\New project\AlkeWallet_Android_MVVM
```

4. Espera la sincronizacion de Gradle.
5. Inicia el backend con `npm start`.
6. Selecciona la configuracion `app`.
7. Ejecuta en emulador o celular fisico.

## Ejecutar En Emulador

1. Crea o inicia un emulador desde Device Manager.
2. Mantiene corriendo el backend.
3. Ejecuta `app` desde Android Studio.

El emulador usa esta URL para llegar al backend del computador:

```text
http://10.0.2.2:3000/api
```

La app ya contempla esa URL en Retrofit.

## Ejecutar En Celular Fisico

1. En el celular activa:

```text
Opciones de desarrollador
Depuracion USB
Instalar via USB
```

2. Conecta el celular por USB.
3. Acepta la autorizacion RSA del computador.
4. Verifica que el celular aparece:

```powershell
adb devices
```

Si `adb` no es reconocido, usa la ruta completa:

```powershell
& "C:\Users\Robin Hood\AppData\Local\Android\Sdk\platform-tools\adb.exe" devices
```

5. Activa el puente USB hacia el backend:

```powershell
adb reverse tcp:3000 tcp:3000
```

Con ruta completa:

```powershell
& "C:\Users\Robin Hood\AppData\Local\Android\Sdk\platform-tools\adb.exe" reverse tcp:3000 tcp:3000
```

6. Confirma el puente:

```powershell
adb reverse --list
```

Debe verse algo similar a:

```text
UsbFfs tcp:3000 tcp:3000
```

7. Ejecuta `app` desde Android Studio.

## Modo Offline

La app usa Room para cache local.

Offline permite:

- Ver perfil cacheado.
- Ver saldo cacheado.
- Ver historial cacheado.
- Recuperar sesion local si el usuario ya habia entrado online.

Offline no permite:

- Registrar usuarios nuevos.
- Hacer login real contra MySQL.
- Depositar dinero.
- Transferir dinero.

Depositos y transferencias requieren backend online para evitar inconsistencias financieras.

## Usuarios De Prueba

Password de prueba para los usuarios demo:

```text
123456
```

Usuarios:

```text
valentina@alke.cl
javier@alke.cl
camila@alke.cl
diego@alke.cl
fernanda@alke.cl
matias@alke.cl
isidora@alke.cl
benjamin@alke.cl
antonia@alke.cl
tomas@alke.cl
```

## Base Local Room

Nombre:

```text
alkewallet_MVVM.db
```

Tablas locales:

```text
local_session
local_profile
local_transaction
```

Ruta interna:

```text
/data/data/com.example.interfazandroid/databases/alkewallet_MVVM.db
```

Para verla en Android Studio:

```text
App Inspection > Database Inspector > alkewallet_MVVM.db
```

## Pruebas

Pruebas unitarias Android, ViewModel y Retrofit:

```powershell
cd "C:\Dev\New project\AlkeWallet_Android_MVVM"
.\gradlew.bat :app:testDebugUnitTest
```

Prueba Room instrumentada:

```powershell
cd "C:\Dev\New project\AlkeWallet_Android_MVVM"
.\gradlew.bat :app:connectedDebugAndroidTest
```

Nota para Xiaomi: si aparece `INSTALL_FAILED_USER_RESTRICTED`, activa `Instalar via USB` en Opciones de desarrollador.

Pruebas backend/API/MySQL:

```powershell
cd "C:\Dev\New project\AlkeWallet_Android_MVVM\backend"
npm test
```

## Generar APK

```powershell
cd "C:\Dev\New project\AlkeWallet_Android_MVVM"
.\gradlew.bat :app:assembleDebug
```

APK generado:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Flujo De Uso

1. Iniciar MySQL.
2. Iniciar backend con `npm start`.
3. Abrir app en Android Studio.
4. Iniciar sesion o registrar usuario.
5. Revisar saldo disponible.
6. Ingresar dinero.
7. Transferir dinero a otro correo registrado.
8. Revisar historial.
9. Probar modo offline cerrando backend o desconectando USB despues de haber sincronizado.

## Archivos Que No Deben Subirse

No subir estos archivos o carpetas:

```text
node_modules/
.gradle/
.idea/
.kotlin/
app/build/
backend/node_modules/
.env
local.properties
```

## Seguridad

Proyecto preparado para evaluacion academica local:

- Password en MySQL como hash.
- Token de sesion.
- Token local cifrado con Android Keystore.
- API con permisos de base separados del usuario root.

Para produccion real faltaria:

- HTTPS real obligatorio.
- Renovacion/expiracion avanzada de tokens.
- Roles y politicas de autorizacion mas completas.
- Monitoreo y logs seguros.
- Backend publicado en servidor externo.
