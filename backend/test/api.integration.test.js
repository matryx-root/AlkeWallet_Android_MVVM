const assert = require("node:assert/strict");
const test = require("node:test");
const { app, pool } = require("../src/server");

let server;
let baseUrl;
const createdEmails = [];
const testMarker = `IT_${Date.now()}`;

function listen(appInstance) {
  return new Promise((resolve) => {
    const instance = appInstance.listen(0, "127.0.0.1", () => resolve(instance));
  });
}

async function request(path, options = {}) {
  const response = await fetch(`${baseUrl}${path}`, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {})
    }
  });
  const text = await response.text();
  const body = text ? JSON.parse(text) : {};
  return { body, response };
}

test.before(async () => {
  server = await listen(app);
  baseUrl = `http://127.0.0.1:${server.address().port}/api`;
});

test.after(async () => {
  if (createdEmails.length > 0) {
    const placeholders = createdEmails.map(() => "?").join(",");
    await pool.query(
      `DELETE t
       FROM wallet_transaccion t
       LEFT JOIN wallet_cuenta from_account ON from_account.cuenta_id = t.from_cuenta_id
       LEFT JOIN usuario sender ON sender.user_id = from_account.user_id
       LEFT JOIN wallet_cuenta to_account ON to_account.cuenta_id = t.to_cuenta_id
       LEFT JOIN usuario receiver ON receiver.user_id = to_account.user_id
       WHERE t.nota LIKE ? OR sender.correo_electronico IN (${placeholders}) OR receiver.correo_electronico IN (${placeholders})`,
      [`${testMarker}%`, ...createdEmails, ...createdEmails]
    );
    await pool.query(`DELETE FROM usuario WHERE correo_electronico IN (${placeholders})`, createdEmails);
  }
  await pool.end();
  await new Promise((resolve) => server.close(resolve));
});

test("wallet schema uses strict 3FN tables, detail view, relationships and constraints", async () => {
  const [walletUserColumns] = await pool.query(
    `SELECT column_name
     FROM information_schema.columns
     WHERE table_schema = DATABASE()
       AND table_name = 'wallet_usuario'`
  );
  const walletUserColumnNames = new Set(walletUserColumns.map((row) => row.COLUMN_NAME || row.column_name));
  assert.equal(walletUserColumnNames.has("nombre"), false);
  assert.equal(walletUserColumnNames.has("correo_electronico"), false);
  assert.equal(walletUserColumnNames.has("password_hash"), false);
  assert.equal(walletUserColumnNames.has("estado"), true);
  assert.equal(walletUserColumnNames.has("fecha_activacion"), true);
  assert.equal(walletUserColumnNames.has("fecha_bloqueo"), true);
  assert.equal(walletUserColumnNames.has("motivo_bloqueo"), true);

  const [legacyUserColumns] = await pool.query(
    `SELECT column_name
     FROM information_schema.columns
     WHERE table_schema = DATABASE()
       AND table_name = 'usuario'
       AND column_name IN ('contrasena', 'saldo')`
  );
  assert.equal(legacyUserColumns.length, 0);

  const [sessionTable] = await pool.query(
    `SELECT table_name
     FROM information_schema.tables
     WHERE table_schema = DATABASE()
       AND table_name = 'wallet_sesion'`
  );
  assert.equal(sessionTable.length, 1);

  const [foreignKeys] = await pool.query(
    `SELECT table_name, column_name, referenced_table_name, referenced_column_name
     FROM information_schema.key_column_usage
     WHERE table_schema = DATABASE()
       AND table_name IN ('wallet_usuario', 'wallet_cuenta', 'wallet_transaccion', 'wallet_sesion')
       AND referenced_table_name IS NOT NULL`
  );
  const fkDescriptions = foreignKeys.map((row) => (
    `${row.TABLE_NAME || row.table_name}.${row.COLUMN_NAME || row.column_name}->${row.REFERENCED_TABLE_NAME || row.referenced_table_name}.${row.REFERENCED_COLUMN_NAME || row.referenced_column_name}`
  ));
  assert.ok(fkDescriptions.includes("wallet_usuario.user_id->usuario.user_id"));
  assert.ok(fkDescriptions.includes("wallet_cuenta.user_id->wallet_usuario.user_id"));
  assert.ok(fkDescriptions.includes("wallet_transaccion.from_cuenta_id->wallet_cuenta.cuenta_id"));
  assert.ok(fkDescriptions.includes("wallet_transaccion.to_cuenta_id->wallet_cuenta.cuenta_id"));
  assert.ok(fkDescriptions.includes("wallet_sesion.user_id->usuario.user_id"));

  const [checks] = await pool.query(
    `SELECT constraint_name
     FROM information_schema.table_constraints
     WHERE table_schema = DATABASE()
       AND table_name IN ('wallet_cuenta', 'wallet_transaccion')
       AND constraint_type = 'CHECK'`
  );
  const checkNames = checks.map((row) => row.CONSTRAINT_NAME || row.constraint_name);
  assert.ok(checkNames.includes("chk_wallet_cuenta_saldo_no_negativo"));
  assert.ok(checkNames.includes("chk_wallet_transaccion_monto_positivo"));
  assert.ok(checkNames.includes("chk_wallet_transaccion_participantes"));
});

test("wallet registration, deposit and transfer are persisted consistently", async () => {
  const senderEmail = `sender.${testMarker.toLowerCase()}@alke.cl`;
  const receiverEmail = `receiver.${testMarker.toLowerCase()}@alke.cl`;
  createdEmails.push(senderEmail, receiverEmail);

  const senderRegister = await request("/auth/register", {
    method: "POST",
    body: JSON.stringify({
      firstName: "Sender",
      lastName: "Integration",
      email: senderEmail,
      password: "123456"
    })
  });
  assert.equal(senderRegister.response.status, 201);
  const senderId = senderRegister.body.user.id;
  const senderToken = senderRegister.body.accessToken;
  assert.ok(senderToken);

  const receiverRegister = await request("/auth/register", {
    method: "POST",
    body: JSON.stringify({
      firstName: "Receiver",
      lastName: "Integration",
      email: receiverEmail,
      password: "123456"
    })
  });
  assert.equal(receiverRegister.response.status, 201);
  const receiverId = receiverRegister.body.user.id;
  const receiverToken = receiverRegister.body.accessToken;
  assert.ok(receiverToken);

  const [createdRows] = await pool.query(
    `SELECT u.user_id, u.nombre, u.correo_electronico, u.password_hash, c.cuenta_id, c.saldo_clp
     FROM usuario u
     INNER JOIN wallet_usuario wu ON wu.user_id = u.user_id
     INNER JOIN wallet_cuenta c ON c.user_id = wu.user_id
     WHERE u.correo_electronico IN (?, ?)
     ORDER BY u.correo_electronico`,
    [senderEmail, receiverEmail]
  );
  assert.equal(createdRows.length, 2);
  assert.equal(createdRows[0].nombre, "Receiver Integration");
  assert.equal(createdRows[1].nombre, "Sender Integration");
  assert.equal(createdRows[0].password_hash.length, 64);
  assert.equal(Number(createdRows[0].saldo_clp), 0);
  assert.equal(Number(createdRows[1].saldo_clp), 0);

  const unauthorizedDashboard = await request(`/users/${senderId}/dashboard`);
  assert.equal(unauthorizedDashboard.response.status, 401);

  const forbiddenDeposit = await request(`/accounts/${senderId}/deposit`, {
    method: "POST",
    headers: { Authorization: `Bearer ${receiverToken}` },
    body: JSON.stringify({ amount: 1000, note: `${testMarker} forbidden deposit` })
  });
  assert.equal(forbiddenDeposit.response.status, 403);

  await assert.rejects(
    () => pool.query("UPDATE wallet_cuenta SET saldo_clp = -1 WHERE user_id = ?", [senderId]),
    /CHECK|constraint/i
  );

  const deposit = await request(`/accounts/${senderId}/deposit`, {
    method: "POST",
    headers: { Authorization: `Bearer ${senderToken}` },
    body: JSON.stringify({ amount: 5000, note: `${testMarker} deposit` })
  });
  assert.equal(deposit.response.status, 200);

  const decimalDeposit = await request(`/accounts/${senderId}/deposit`, {
    method: "POST",
    headers: { Authorization: `Bearer ${senderToken}` },
    body: JSON.stringify({ amount: 10.5, note: `${testMarker} decimal deposit` })
  });
  assert.equal(decimalDeposit.response.status, 400);

  const transfer = await request("/transfers", {
    method: "POST",
    headers: { Authorization: `Bearer ${senderToken}` },
    body: JSON.stringify({
      fromUserId: senderId,
      toEmail: receiverEmail,
      amount: 1500,
      note: `${testMarker} transfer`
    })
  });
  assert.equal(transfer.response.status, 200);

  const senderDashboard = await request(`/users/${senderId}/dashboard`, {
    headers: { Authorization: `Bearer ${senderToken}` }
  });
  const receiverDashboard = await request(`/users/${receiverId}/dashboard`, {
    headers: { Authorization: `Bearer ${receiverToken}` }
  });
  assert.equal(senderDashboard.response.status, 200);
  assert.equal(receiverDashboard.response.status, 200);
  assert.equal(Number(senderDashboard.body.user.balance_clp), 3500);
  assert.equal(Number(receiverDashboard.body.user.balance_clp), 1500);

  const senderTransfers = senderDashboard.body.transactions.filter((transaction) => transaction.note === `${testMarker} transfer`);
  const receiverTransfers = receiverDashboard.body.transactions.filter((transaction) => transaction.note === `${testMarker} transfer`);
  assert.deepEqual(senderTransfers.map((transaction) => transaction.type), ["TRANSFER_OUT"]);
  assert.deepEqual(receiverTransfers.map((transaction) => transaction.type), ["TRANSFER_IN"]);

  const [transferRows] = await pool.query(
    "SELECT tipo, COUNT(*) AS total FROM wallet_transaccion WHERE nota = ? GROUP BY tipo",
    [`${testMarker} transfer`]
  );
  assert.deepEqual(
    transferRows.map((row) => ({ tipo: row.tipo, total: Number(row.total) })),
    [{ tipo: "TRANSFER", total: 1 }]
  );

  await assert.rejects(
    () => pool.query(
      `INSERT INTO wallet_transaccion (from_cuenta_id, to_cuenta_id, tipo, monto_clp, currency_id, nota)
       VALUES (?, ?, 'TRANSFER', 100, 1, ?)`,
      [createdRows[0].cuenta_id, createdRows[0].cuenta_id, `${testMarker} invalid self transfer`]
    ),
    /CHECK|constraint/i
  );

  const [balances] = await pool.query(
    "SELECT user_id, saldo_clp FROM wallet_cuenta WHERE user_id IN (?, ?) ORDER BY user_id",
    [senderId, receiverId]
  );
  assert.deepEqual(balances.map((row) => Number(row.saldo_clp)), [3500, 1500]);

  const logout = await request("/auth/logout", {
    method: "POST",
    headers: { Authorization: `Bearer ${senderToken}` },
    body: JSON.stringify({})
  });
  assert.equal(logout.response.status, 200);

  const revokedDashboard = await request(`/users/${senderId}/dashboard`, {
    headers: { Authorization: `Bearer ${senderToken}` }
  });
  assert.equal(revokedDashboard.response.status, 401);
});
