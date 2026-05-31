# Alke Wallet API

API local para conectar la app Android con MySQL Workbench.

## Configurar MySQL Workbench

En MySQL Workbench ejecuta estos scripts, en este orden:

1. `C:\Dev\New project\AlkeWallet_Android_MVVM\backend\sql\workbench_alkewallet.sql`
2. `C:\Dev\New project\AlkeWallet_Android_MVVM\backend\sql\create_api_user.sql`
3. `C:\Dev\New project\AlkeWallet_Android_MVVM\backend\sql\admin_finalize_alkewallet.sql`

El primer script prepara la base `alkewallet_MVVM`, crea `usuario`, `wallet_usuario`, `wallet_cuenta`, `wallet_transaccion`, `wallet_sesion` y `moneda`, y carga 10 clientes demo.

El segundo script crea el usuario local `alkewallet_app` para que la API pueda conectarse a MySQL sin usar `root`.

El tercero limpia la tabla temporal `codex_perm_test`, crea la vista `wallet_usuario_detalle` y deja los permisos necesarios para vistas y mantenimiento local.

Tambien puedes ejecutar la preparacion completa desde PowerShell:

```powershell
cd "C:\Dev\New project\AlkeWallet_Android_MVVM\backend"
.\setup-mysql.ps1
```

Cuando pida la password, escribe la password del usuario `root` de MySQL.

Clientes demo:

- `valentina@alke.cl`
- `javier@alke.cl`
- `camila@alke.cl`
- `diego@alke.cl`
- `fernanda@alke.cl`
- `matias@alke.cl`
- `isidora@alke.cl`
- `benjamin@alke.cl`
- `antonia@alke.cl`
- `tomas@alke.cl`

Password de todos: `123456`

## Levantar API

```powershell
cd "C:\Dev\New project\AlkeWallet_Android_MVVM\backend"
npm.cmd start
```

La API usa HTTP para desarrollo local con telefono/emulador. Para despliegue, puedes activar HTTPS configurando `HTTPS_KEY_PATH` y `HTTPS_CERT_PATH` en `.env`.

## Pruebas automatizadas

```powershell
cd "C:\Dev\New project\AlkeWallet_Android_MVVM\backend"
npm.cmd test
```

Las pruebas validan reglas de negocio de wallet, restricciones de base de datos y un flujo real contra MySQL: registro, creacion de `wallet_usuario`, cuenta, deposito, transferencia, saldo y dashboard sin transacciones duplicadas.

## Modelo de datos 3FN

- `usuario`: datos personales, correo unico y `password_hash`; no guarda saldo ni contrasena en texto plano.
- `wallet_usuario`: perfil wallet del usuario; guarda solo datos propios de wallet: `estado`, `fecha_activacion`, `fecha_bloqueo` y `motivo_bloqueo`.
- `wallet_cuenta`: saldo oficial en CLP, una cuenta por usuario wallet, con restriccion de saldo no negativo.
- `wallet_transaccion`: movimientos de wallet; una transferencia se guarda una sola vez con cuenta origen y cuenta destino.
- `wallet_sesion`: sesiones firmadas y revocables para proteger dashboard, depositos, transferencias y logout.
- `moneda`: catalogo de monedas, actualmente `CLP`.
- `wallet_usuario_detalle`: vista de consulta para Workbench que muestra usuario, wallet y saldo sin duplicar columnas en tablas.

## Android Emulator

La app Android usa `http://10.0.2.2:3000/api`, que es la direccion especial para llegar desde el emulador al backend local de Windows.

Manten la API levantada antes de abrir la app en el emulador.
