# AlkeWallet Android MVVM — Agent Guide

## Two projects in one repo

| Layer | Path | Tech | Entrypoint |
|-------|------|------|------------|
| Android app | `app/` | Kotlin, MVVM, XML layouts, Retrofit, Room, KSP | `SplashActivity` (launcher), `AlkeWalletApplication.onCreate` inits `ApiClient` |
| Backend API | `backend/` | Node.js, Express 5, `mysql2/promise`, custom JWT-like tokens | `backend/src/server.js` |

## Android — key non-obvious facts

- **Retrofit fallback**: `RetrofitWalletClient` tries 3 base URLs in order (`127.0.0.1`, `10.0.2.2`, `192.168.1.13`). Emulator uses `10.0.2.2`. Physical device needs `adb reverse tcp:3000 tcp:3000` then uses `127.0.0.1`.
- **DI**: manual singleton via `object AppContainer` — no Hilt/Dagger/Koin.
- **ViewModel creation**: each ViewModel has a `companion object { fun factory(context) }` that wires `AppContainer` manually.
- **Room schema export** enabled via KSP arg: `room.schemaLocation=$projectDir/schemas`. Run `.gradlew.bat :app:kspDebugKotlin` to regenerate.
- **Security**: token encrypted via `AndroidKeystoreTokenCodec` before storing in SharedPrefs + Room. Uses custom JWT-like tokens (not standard `jsonwebtoken` lib) — `crypto.createHmac("sha256")` in `walletLogic.js`.
- **Application ID**: `com.example.interfazandroid`

## Backend — key non-obvious facts

- **DB setup order** (MySQL Workbench): `workbench_alkewallet.sql` → `create_api_user.sql` → `admin_finalize_alkewallet.sql`. Or use `backend/setup-mysql.ps1` (prompts for root password).
- **`.env` required**: copy from `backend/.env.example`. Fields: `DB_USER=alkewallet_app`, `DB_PASSWORD=AlkeWallet123!`, `SESSION_SECRET`, `SESSION_TTL_SECONDS=28800`.
- **API base**: `http://127.0.0.1:3000/api`. Health: `GET /api/health`.
- **Error responses**: the server normalizes MySQL errors into user-facing messages (access denied → hint to run `create_api_user.sql`).
- **Test order matters**: `npm run test:unit` (wallet logic) before `npm run test:integration` (needs running MySQL + configured DB).

## Exact commands

```powershell
# Android — pruebas unitarias
.\gradlew.bat :app:testDebugUnitTest

# Android — prueba instrumentada de Room (requiere emulador/dispositivo)
.\gradlew.bat :app:connectedDebugAndroidTest

# Android — APK debug
.\gradlew.bat :app:assembleDebug

# Backend — iniciar API
cd backend; npm.cmd start

# Backend — todas las pruebas (unitarias + integracion)
cd backend; npm.cmd test

# Backend — solo unitarias (sin DB)
cd backend; npm run test:unit

# Backend — solo integracion (requiere DB)
cd backend; npm run test:integration
```

## Architecture flow

```
Activity (XML layout)
  → ViewModel (StateFlow)
    → Repository (AuthRepository / WalletRepository / ProfileRepository)
      → WalletRemoteDataSource (Retrofit — fallback over multiple URLs)
      → WalletLocalRepository (Room — 3 tables: local_session, local_profile, local_transaction)
```

## Test users

All passwords: `123456`. Emails: `valentina@alke.cl` … `tomas@alke.cl` (10 users in `README.md`).
