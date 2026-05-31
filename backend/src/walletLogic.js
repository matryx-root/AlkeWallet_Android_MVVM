const crypto = require("crypto");

function hashPassword(password) {
  return crypto.createHash("sha256").update(password).digest("hex");
}

function hashToken(token) {
  return crypto.createHash("sha256").update(token).digest("hex");
}

function base64UrlEncode(value) {
  return Buffer.from(JSON.stringify(value))
    .toString("base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");
}

function base64UrlDecode(value) {
  const padded = `${value}${"=".repeat((4 - (value.length % 4)) % 4)}`;
  const normalized = padded.replace(/-/g, "+").replace(/_/g, "/");
  return JSON.parse(Buffer.from(normalized, "base64").toString("utf8"));
}

function signTokenPayload(encodedPayload, secret) {
  return crypto
    .createHmac("sha256", secret)
    .update(encodedPayload)
    .digest("base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");
}

function createSessionToken(user, secret, ttlSeconds = 8 * 60 * 60) {
  const now = Math.floor(Date.now() / 1000);
  const payload = {
    sid: crypto.randomUUID(),
    sub: String(user.user_id),
    email: user.correo_electronico,
    iat: now,
    exp: now + ttlSeconds
  };
  const encodedPayload = base64UrlEncode(payload);
  const signature = signTokenPayload(encodedPayload, secret);
  return {
    token: `${encodedPayload}.${signature}`,
    payload
  };
}

function verifySessionToken(token, secret) {
  const [encodedPayload, signature] = String(token || "").split(".");
  if (!encodedPayload || !signature) {
    const error = new Error("Sesion no valida");
    error.status = 401;
    throw error;
  }

  const expectedSignature = signTokenPayload(encodedPayload, secret);
  const actualBuffer = Buffer.from(signature);
  const expectedBuffer = Buffer.from(expectedSignature);
  if (actualBuffer.length !== expectedBuffer.length || !crypto.timingSafeEqual(actualBuffer, expectedBuffer)) {
    const error = new Error("Sesion no valida");
    error.status = 401;
    throw error;
  }

  const payload = base64UrlDecode(encodedPayload);
  if (!payload.exp || payload.exp < Math.floor(Date.now() / 1000)) {
    const error = new Error("Sesion expirada");
    error.status = 401;
    throw error;
  }
  return payload;
}

function normalizeEmail(email) {
  const normalized = String(email || "").trim().toLowerCase();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(normalized)) {
    const error = new Error("El correo electronico no es valido");
    error.status = 400;
    throw error;
  }
  return normalized;
}

function assertValidPassword(password) {
  if (String(password || "").length < 6) {
    const error = new Error("La contrasena debe tener al menos 6 caracteres");
    error.status = 400;
    throw error;
  }
}

function splitName(nombre) {
  const parts = String(nombre || "").trim().split(/\s+/).filter(Boolean);
  return {
    firstName: parts.shift() || "",
    lastName: parts.join(" ")
  };
}

function toApiUser(row) {
  const name = splitName(row.nombre);
  return {
    id: row.user_id,
    firstName: name.firstName,
    lastName: name.lastName,
    email: row.correo_electronico
  };
}

function requireFields(body, fields) {
  const missing = fields.filter((field) => !String(body[field] || "").trim());
  if (missing.length > 0) {
    const error = new Error(`Faltan campos: ${missing.join(", ")}`);
    error.status = 400;
    throw error;
  }
}

function assertPositiveAmount(value) {
  const amount = Number(value);
  if (!Number.isSafeInteger(amount) || amount <= 0) {
    const error = new Error("El monto debe ser mayor a cero");
    error.status = 400;
    throw error;
  }
  return amount;
}

function dashboardTransactionWhere(alias = "t") {
  return dashboardTransactionWhereForAccounts(alias, "from_account", "to_account");
}

function dashboardTransactionWhereForAccounts(alias = "t", fromAccountAlias = "from_account", toAccountAlias = "to_account") {
  return `(
    (${alias}.tipo = 'DEPOSIT' AND ${toAccountAlias}.user_id = ?)
    OR (${alias}.tipo = 'TRANSFER' AND (${fromAccountAlias}.user_id = ? OR ${toAccountAlias}.user_id = ?))
  )`;
}

function dashboardTransactionParams(userId) {
  return [userId, userId, userId];
}

function dashboardTransactionTypeCase(alias = "t", fromAccountAlias = "from_account") {
  return `CASE
    WHEN ${alias}.tipo = 'DEPOSIT' THEN 'DEPOSIT'
    WHEN ${fromAccountAlias}.user_id = ? THEN 'TRANSFER_OUT'
    ELSE 'TRANSFER_IN'
  END`;
}

function dashboardTransactionTypeParams(userId) {
  return [userId];
}

function getDashboardTransactionType(transaction, userId) {
  if (transaction.tipo === "DEPOSIT") {
    return "DEPOSIT";
  }
  if (transaction.tipo === "TRANSFER") {
    return Number(transaction.from_user_id) === Number(userId) ? "TRANSFER_OUT" : "TRANSFER_IN";
  }
  return transaction.tipo;
}

function isDashboardTransactionForUser(transaction, userId) {
  const currentUserId = Number(userId);
  if (transaction.tipo === "DEPOSIT") {
    return Number(transaction.to_user_id) === currentUserId;
  }
  if (transaction.tipo === "TRANSFER") {
    return Number(transaction.from_user_id) === currentUserId || Number(transaction.to_user_id) === currentUserId;
  }
  return false;
}

module.exports = {
  assertPositiveAmount,
  dashboardTransactionParams,
  dashboardTransactionTypeCase,
  dashboardTransactionTypeParams,
  dashboardTransactionWhere,
  dashboardTransactionWhereForAccounts,
  createSessionToken,
  getDashboardTransactionType,
  hashPassword,
  hashToken,
  isDashboardTransactionForUser,
  assertValidPassword,
  normalizeEmail,
  requireFields,
  splitName,
  toApiUser,
  verifySessionToken
};
