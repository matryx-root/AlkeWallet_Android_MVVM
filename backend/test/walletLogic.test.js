const assert = require("node:assert/strict");
const test = require("node:test");
const {
  assertPositiveAmount,
  dashboardTransactionParams,
  dashboardTransactionTypeCase,
  dashboardTransactionTypeParams,
  dashboardTransactionWhere,
  getDashboardTransactionType,
  hashPassword,
  isDashboardTransactionForUser,
  normalizeEmail,
  splitName
} = require("../src/walletLogic");

test("splitName separates first name and full last name", () => {
  assert.deepEqual(splitName("Antonio Banderas Perez"), {
    firstName: "Antonio",
    lastName: "Banderas Perez"
  });
});

test("hashPassword keeps passwords out of plain text comparisons", () => {
  assert.equal(hashPassword("123456").length, 64);
  assert.notEqual(hashPassword("123456"), "123456");
});

test("assertPositiveAmount accepts positive values and rejects invalid money", () => {
  assert.equal(assertPositiveAmount("2500"), 2500);
  assert.throws(() => assertPositiveAmount("0"), /mayor a cero/);
  assert.throws(() => assertPositiveAmount("-100"), /mayor a cero/);
  assert.throws(() => assertPositiveAmount("10.5"), /mayor a cero/);
  assert.throws(() => assertPositiveAmount("abc"), /mayor a cero/);
});

test("normalizeEmail lowercases valid email and rejects unsafe values", () => {
  assert.equal(normalizeEmail("  Valentina@Alke.cl "), "valentina@alke.cl");
  assert.throws(() => normalizeEmail("correo-invalido"), /no es valido/);
});

test("dashboard filter shows a normalized transfer from each user perspective", () => {
  const transfer = { tipo: "TRANSFER", from_user_id: 20, to_user_id: 10 };

  assert.equal(isDashboardTransactionForUser(transfer, 20), true);
  assert.equal(isDashboardTransactionForUser(transfer, 10), true);
  assert.equal(isDashboardTransactionForUser(transfer, 30), false);
  assert.equal(getDashboardTransactionType(transfer, 20), "TRANSFER_OUT");
  assert.equal(getDashboardTransactionType(transfer, 10), "TRANSFER_IN");
});

test("dashboard SQL uses normalized wallet transaction rules", () => {
  const where = dashboardTransactionWhere("t");
  const typeCase = dashboardTransactionTypeCase("t", "from_account");
  assert.match(where, /DEPOSIT/);
  assert.match(where, /TRANSFER/);
  assert.match(typeCase, /TRANSFER_OUT/);
  assert.deepEqual(dashboardTransactionParams(9), [9, 9, 9]);
  assert.deepEqual(dashboardTransactionTypeParams(9), [9]);
});
