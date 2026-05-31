const cors = require("cors");
const dotenv = require("dotenv");
const express = require("express");
const fs = require("fs");
const https = require("https");
const mysql = require("mysql2/promise");
const {
  assertPositiveAmount,
  assertValidPassword,
  createSessionToken,
  dashboardTransactionParams,
  dashboardTransactionTypeCase,
  dashboardTransactionTypeParams,
  dashboardTransactionWhere,
  hashPassword,
  hashToken,
  normalizeEmail,
  requireFields,
  toApiUser,
  verifySessionToken
} = require("./walletLogic");

dotenv.config();

const app = express();
app.use(cors());
app.use(express.json());

const port = Number(process.env.PORT || 3000);
const sessionSecret = process.env.SESSION_SECRET || process.env.JWT_SECRET || "alkewallet-local-dev-secret-change-me";
const sessionTtlSeconds = Number(process.env.SESSION_TTL_SECONDS || 8 * 60 * 60);

const pool = mysql.createPool({
  host: process.env.DB_HOST || "127.0.0.1",
  port: Number(process.env.DB_PORT || 3306),
  user: process.env.DB_USER || "root",
  password: process.env.DB_PASSWORD || "",
  database: process.env.DB_NAME || "alkewallet_MVVM",
  waitForConnections: true,
  connectionLimit: 10
});

function getPublicError(error) {
  if (error.code === "ER_ACCESS_DENIED_ERROR") {
    return {
      status: 503,
      message: "MySQL rechazo el acceso. Ejecuta create_api_user.sql en Workbench y reinicia la API."
    };
  }

  if (error.code === "ER_NO_SUCH_TABLE" || error.code === "ER_BAD_FIELD_ERROR") {
    return {
      status: 503,
      message: "La base alkewallet_MVVM no esta preparada. Ejecuta workbench_alkewallet.sql en Workbench."
    };
  }

  return {
    status: error.status || 500,
    message: error.message || "Error interno del servidor"
  };
}

async function getUserById(userId) {
  const [rows] = await pool.query(
    `SELECT u.user_id, u.nombre, u.correo_electronico, c.cuenta_id, c.saldo_clp
     FROM usuario u
     INNER JOIN wallet_usuario wu ON wu.user_id = u.user_id
     INNER JOIN wallet_cuenta c ON c.user_id = wu.user_id
     WHERE u.user_id = ? AND wu.estado = 'ACTIVA'`,
    [userId]
  );
  return rows[0];
}

async function findUserByEmail(email, client = pool, forUpdate = false) {
  const [rows] = await client.query(
    `SELECT u.user_id, u.nombre, u.correo_electronico, c.cuenta_id, c.saldo_clp
     FROM usuario u
     INNER JOIN wallet_usuario wu ON wu.user_id = u.user_id
     INNER JOIN wallet_cuenta c ON c.user_id = wu.user_id
     WHERE u.correo_electronico = ? AND wu.estado = 'ACTIVA'
     ${forUpdate ? "FOR UPDATE" : ""}`,
    [email]
  );
  return rows[0];
}

function mysqlDateTimeFromEpoch(epochSeconds) {
  return new Date(epochSeconds * 1000).toISOString().slice(0, 19).replace("T", " ");
}

async function issueSession(client, user) {
  const session = createSessionToken(user, sessionSecret, sessionTtlSeconds);
  await client.query(
    `INSERT INTO wallet_sesion (session_id, user_id, token_hash, expires_at)
     VALUES (?, ?, ?, ?)`,
    [
      session.payload.sid,
      user.user_id,
      hashToken(session.token),
      mysqlDateTimeFromEpoch(session.payload.exp)
    ]
  );
  return session.token;
}

function getBearerToken(req) {
  const authorization = req.get("Authorization") || "";
  const match = authorization.match(/^Bearer\s+(.+)$/i);
  return match ? match[1] : "";
}

async function requireAuth(req, res, next) {
  try {
    const token = getBearerToken(req);
    const payload = verifySessionToken(token, sessionSecret);
    const [rows] = await pool.query(
      `SELECT s.session_id, s.user_id, u.correo_electronico
       FROM wallet_sesion s
       INNER JOIN usuario u ON u.user_id = s.user_id
       INNER JOIN wallet_usuario wu ON wu.user_id = u.user_id
       WHERE s.session_id = ?
         AND s.token_hash = ?
         AND s.revoked_at IS NULL
         AND s.expires_at > CURRENT_TIMESTAMP
         AND wu.estado = 'ACTIVA'`,
      [payload.sid, hashToken(token)]
    );
    if (rows.length === 0) {
      return res.status(401).json({ error: "Sesion no valida o expirada" });
    }
    req.auth = {
      sessionId: rows[0].session_id,
      userId: Number(rows[0].user_id),
      email: rows[0].correo_electronico
    };
    next();
  } catch (error) {
    next(error);
  }
}

function requireSameUser(userId, req, res) {
  if (Number(userId) !== Number(req.auth.userId)) {
    res.status(403).json({ error: "No autorizado para operar esta cuenta" });
    return false;
  }
  return true;
}

app.get("/api/health", async (_req, res, next) => {
  try {
    await pool.query("SELECT 1");
    res.json({ ok: true, database: process.env.DB_NAME || "alkewallet_MVVM" });
  } catch (error) {
    next(error);
  }
});

app.get("/api/customers", requireAuth, async (_req, res, next) => {
  try {
    const [rows] = await pool.query(
      `SELECT u.user_id AS id, u.nombre AS name, u.correo_electronico AS email, c.saldo_clp AS balance
       FROM usuario u
       INNER JOIN wallet_usuario wu ON wu.user_id = u.user_id
       INNER JOIN wallet_cuenta c ON c.user_id = wu.user_id
       WHERE wu.estado = 'ACTIVA'
       ORDER BY u.user_id`
    );
    res.json({ customers: rows });
  } catch (error) {
    next(error);
  }
});

app.post("/api/auth/register", async (req, res, next) => {
  const connection = await pool.getConnection();
  try {
    requireFields(req.body, ["firstName", "lastName", "email", "password"]);
    assertValidPassword(req.body.password);
    const email = normalizeEmail(req.body.email);
    const nombre = `${req.body.firstName.trim()} ${req.body.lastName.trim()}`.trim();

    const [existing] = await connection.query(
      "SELECT user_id FROM usuario WHERE correo_electronico = ?",
      [email]
    );
    if (existing.length > 0) {
      const error = new Error("El correo ya esta registrado");
      error.status = 409;
      throw error;
    }

    await connection.beginTransaction();
    const [result] = await connection.query(
      `INSERT INTO usuario (nombre, correo_electronico, password_hash)
       VALUES (?, ?, ?)`,
      [nombre, email, hashPassword(req.body.password)]
    );
    await connection.query(
      "INSERT INTO wallet_usuario (user_id, estado) VALUES (?, 'ACTIVA')",
      [result.insertId]
    );
    await connection.query(
      "INSERT INTO wallet_cuenta (user_id, currency_id, saldo_clp) VALUES (?, 1, 0)",
      [result.insertId]
    );
    const user = {
      user_id: result.insertId,
      nombre,
      correo_electronico: email
    };
    const accessToken = await issueSession(connection, user);
    await connection.commit();

    res.status(201).json({
      user: {
        id: result.insertId,
        firstName: req.body.firstName.trim(),
        lastName: req.body.lastName.trim(),
        email
      },
      accessToken
    });
  } catch (error) {
    await connection.rollback();
    next(error);
  } finally {
    connection.release();
  }
});

app.post("/api/auth/login", async (req, res, next) => {
  try {
    requireFields(req.body, ["email", "password"]);
    const email = normalizeEmail(req.body.email);
    const [rows] = await pool.query(
      `SELECT u.user_id, u.nombre, u.correo_electronico
       FROM usuario u
       INNER JOIN wallet_usuario wu ON wu.user_id = u.user_id
       WHERE u.correo_electronico = ?
         AND u.password_hash = ?
         AND wu.estado = 'ACTIVA'`,
      [email, hashPassword(req.body.password)]
    );

    if (rows.length === 0) {
      return res.status(401).json({ error: "Credenciales incorrectas" });
    }

    const accessToken = await issueSession(pool, rows[0]);
    res.json({ user: toApiUser(rows[0]), accessToken });
  } catch (error) {
    next(error);
  }
});

app.post("/api/auth/logout", requireAuth, async (req, res, next) => {
  try {
    await pool.query(
      "UPDATE wallet_sesion SET revoked_at = CURRENT_TIMESTAMP WHERE session_id = ?",
      [req.auth.sessionId]
    );
    res.json({ ok: true });
  } catch (error) {
    next(error);
  }
});

app.get("/api/users/:userId/dashboard", requireAuth, async (req, res, next) => {
  try {
    if (!requireSameUser(req.params.userId, req, res)) return;
    const user = await getUserById(req.params.userId);
    if (!user) {
      return res.status(404).json({ error: "Usuario no encontrado" });
    }

    const [transactions] = await pool.query(
      `SELECT t.transaccion_id AS id,
              ${dashboardTransactionTypeCase("t", "from_account")} AS type,
              t.monto_clp AS amount_clp,
              t.nota AS note,
              t.created_at,
              sender.correo_electronico AS sender_email,
              sender.nombre AS sender_name,
              receiver.correo_electronico AS receiver_email,
              receiver.nombre AS receiver_name
       FROM wallet_transaccion t
       LEFT JOIN wallet_cuenta from_account ON from_account.cuenta_id = t.from_cuenta_id
       LEFT JOIN usuario sender ON sender.user_id = from_account.user_id
       LEFT JOIN wallet_cuenta to_account ON to_account.cuenta_id = t.to_cuenta_id
       LEFT JOIN usuario receiver ON receiver.user_id = to_account.user_id
       WHERE ${dashboardTransactionWhere("t")}
       ORDER BY t.created_at DESC, t.transaccion_id DESC
       LIMIT 20`,
      [
        ...dashboardTransactionTypeParams(req.params.userId),
        ...dashboardTransactionParams(req.params.userId)
      ]
    );

    res.json({
      user: {
        ...toApiUser(user),
        balance_clp: user.saldo_clp
      },
      transactions
    });
  } catch (error) {
    next(error);
  }
});

app.post("/api/accounts/:userId/deposit", requireAuth, async (req, res, next) => {
  const connection = await pool.getConnection();
  try {
    if (!requireSameUser(req.params.userId, req, res)) return;
    const amount = assertPositiveAmount(req.body.amount);

    await connection.beginTransaction();
    const [accounts] = await connection.query(
      `SELECT c.cuenta_id
       FROM wallet_cuenta c
       INNER JOIN wallet_usuario wu ON wu.user_id = c.user_id
       WHERE c.user_id = ? AND wu.estado = 'ACTIVA'
       FOR UPDATE`,
      [req.params.userId]
    );
    if (accounts.length === 0) {
      throw Object.assign(new Error("Cuenta wallet no encontrada"), { status: 404 });
    }
    await connection.query(
      "UPDATE wallet_cuenta SET saldo_clp = saldo_clp + ? WHERE cuenta_id = ?",
      [amount, accounts[0].cuenta_id]
    );
    await connection.query(
      `INSERT INTO wallet_transaccion (from_cuenta_id, to_cuenta_id, tipo, monto_clp, currency_id, nota)
       VALUES (NULL, ?, 'DEPOSIT', ?, 1, ?)`,
      [accounts[0].cuenta_id, amount, req.body.note || "Ingreso de dinero"]
    );
    await connection.commit();

    res.json({ ok: true, user: await getUserById(req.params.userId) });
  } catch (error) {
    await connection.rollback();
    next(error);
  } finally {
    connection.release();
  }
});

app.post("/api/transfers", requireAuth, async (req, res, next) => {
  const connection = await pool.getConnection();
  try {
    requireFields(req.body, ["fromUserId", "toEmail", "amount"]);
    if (!requireSameUser(req.body.fromUserId, req, res)) return;
    const amount = assertPositiveAmount(req.body.amount);

    await connection.beginTransaction();

    const [senderRows] = await connection.query(
      `SELECT c.cuenta_id, c.user_id, c.saldo_clp
       FROM wallet_cuenta c
       INNER JOIN wallet_usuario wu ON wu.user_id = c.user_id
       WHERE c.user_id = ? AND wu.estado = 'ACTIVA'
       FOR UPDATE`,
      [req.body.fromUserId]
    );
    if (senderRows.length === 0) {
      throw Object.assign(new Error("Usuario origen no encontrado"), { status: 404 });
    }
    if (Number(senderRows[0].saldo_clp) < amount) {
      throw Object.assign(new Error("Saldo insuficiente"), { status: 400 });
    }

    const receiver = await findUserByEmail(normalizeEmail(req.body.toEmail), connection, true);
    if (!receiver) {
      throw Object.assign(new Error("Destinatario no encontrado"), { status: 404 });
    }
    if (Number(receiver.user_id) === Number(req.body.fromUserId)) {
      throw Object.assign(new Error("No puedes transferirte a ti mismo"), { status: 400 });
    }

    await connection.query(
      "UPDATE wallet_cuenta SET saldo_clp = saldo_clp - ? WHERE cuenta_id = ?",
      [amount, senderRows[0].cuenta_id]
    );
    await connection.query(
      "UPDATE wallet_cuenta SET saldo_clp = saldo_clp + ? WHERE cuenta_id = ?",
      [amount, receiver.cuenta_id]
    );
    await connection.query(
      `INSERT INTO wallet_transaccion (from_cuenta_id, to_cuenta_id, tipo, monto_clp, currency_id, nota)
       VALUES (?, ?, 'TRANSFER', ?, 1, ?)`,
      [senderRows[0].cuenta_id, receiver.cuenta_id, amount, req.body.note || "Transferencia"]
    );

    await connection.commit();
    res.json({ ok: true, user: await getUserById(req.body.fromUserId) });
  } catch (error) {
    await connection.rollback();
    next(error);
  } finally {
    connection.release();
  }
});

app.use((error, _req, res, _next) => {
  const publicError = getPublicError(error);
  if (publicError.status >= 500) {
    console.error(error);
  }
  res.status(publicError.status).json({
    error: publicError.message
  });
});

function start() {
  if (process.env.HTTPS_KEY_PATH && process.env.HTTPS_CERT_PATH) {
    const serverOptions = {
      key: fs.readFileSync(process.env.HTTPS_KEY_PATH),
      cert: fs.readFileSync(process.env.HTTPS_CERT_PATH)
    };
    return https.createServer(serverOptions, app).listen(port, "0.0.0.0", () => {
      console.log(`Alke Wallet API running on https://0.0.0.0:${port}`);
      console.log(`Database: ${process.env.DB_NAME || "alkewallet_MVVM"}`);
    });
  }

  return app.listen(port, "0.0.0.0", () => {
    console.log(`Alke Wallet API running on http://0.0.0.0:${port}`);
    console.log(`Database: ${process.env.DB_NAME || "alkewallet_MVVM"}`);
  });
}

if (require.main === module) {
  start();
}

module.exports = {
  app,
  pool,
  start
};
