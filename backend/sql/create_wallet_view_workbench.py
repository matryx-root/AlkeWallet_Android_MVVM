import grt
from workbench.db_utils import MySQLConnection

SQL_STATEMENTS = [
    "USE `alkewallet_MVVM`",
    "DROP TABLE IF EXISTS codex_perm_test",
    """
    CREATE OR REPLACE VIEW wallet_usuario_detalle AS
    SELECT
      wu.user_id,
      u.nombre,
      u.correo_electronico,
      u.password_hash,
      wu.estado,
      wu.fecha_activacion,
      wu.fecha_bloqueo,
      wu.motivo_bloqueo,
      c.cuenta_id,
      c.saldo_clp,
      c.currency_id,
      wu.created_at,
      wu.updated_at
    FROM wallet_usuario wu
    INNER JOIN usuario u ON u.user_id = wu.user_id
    LEFT JOIN wallet_cuenta c ON c.user_id = wu.user_id
    """,
]

connection_info = None
for candidate in grt.root.wb.rdbmsMgmt.storedConns:
    if candidate.name == "Local instance MySQL97":
        connection_info = candidate
        break

if connection_info is None:
    raise RuntimeError("No se encontro la conexion Local instance MySQL97")

connection = MySQLConnection(connection_info)
connection.connect()
try:
    for statement in SQL_STATEMENTS:
        connection.execute(statement)
finally:
    connection.disconnect()
