#!/bin/bash
# Resetea el MFA de una cuenta cuando el usuario perdió su autenticador.
#
# Uso:
#   ./scripts/reset-mfa-user.sh esantana@rannik.com
#   ./scripts/reset-mfa-user.sh --email esantana@rannik.com
#   ./scripts/reset-mfa-user.sh --yes esantana@rannik.com    # sin confirmación
#
# Efecto: borra el secreto, deshabilita y desbloquea el MFA, limpia intentos
# fallidos, invalida los códigos de recuperación pendientes, revoca las sesiones
# (tokens_valid_from) y deja el rastro en auth.audit_event. En el próximo login
# el usuario recibe 428 MFA_ENROLLMENT_REQUIRED y vuelve a enrolarse.
#
# Pensado para soporte en servidores sin sesión de admin disponible (EC2/k8s):
# es el equivalente por consola de Settings → Usuarios → Resetear MFA.

set -euo pipefail

EMAIL=""
ASSUME_YES=0

while [ $# -gt 0 ]; do
    case "$1" in
        --email) EMAIL="${2:-}"; shift 2 ;;
        --yes|-y) ASSUME_YES=1; shift ;;
        -h|--help)
            grep '^#' "$0" | sed 's/^# \{0,1\}//'
            exit 0 ;;
        -*) echo "Opción desconocida: $1" >&2; exit 2 ;;
        *) EMAIL="$1"; shift ;;
    esac
done

if [ -z "$EMAIL" ]; then
    echo "ERROR: indica el correo del usuario." >&2
    echo "Uso: $0 [--yes] <email>" >&2
    exit 2
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"

if [ -f "$PROJECT_ROOT/.env" ]; then
    set -a
    # shellcheck disable=SC1091
    . "$PROJECT_ROOT/.env"
    set +a
fi

# El .env suele dejar POSTGRES_HOST comentado: se asume el mismo default que
# los servicios y los scripts de backup.
POSTGRES_HOST="${POSTGRES_HOST:-127.0.0.1}"
POSTGRES_PORT="${POSTGRES_PORT:-5432}"
POSTGRES_DB="${POSTGRES_DB:-aircargo}"
: "${POSTGRES_USER:?POSTGRES_USER not set}"
: "${POSTGRES_PASSWORD:?POSTGRES_PASSWORD not set}"

psql_cmd() {
    PGPASSWORD="$POSTGRES_PASSWORD" psql \
        -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
        -v ON_ERROR_STOP=1 -P pager=off "$@"
}

echo "========================================="
echo "Reset de MFA: $EMAIL"
echo "BD: $POSTGRES_DB@$POSTGRES_HOST:$POSTGRES_PORT"
echo "========================================="

# Nota: `psql -c` NO interpola variables (:email); por stdin sí.
USER_ID="$(psql_cmd -t -A -v email="$EMAIL" <<'SQL' | tr -d '[:space:]'
SELECT id FROM auth.app_user WHERE lower(email) = lower(:'email');
SQL
)"

if [ -z "$USER_ID" ]; then
    echo "ERROR: usuario no encontrado: $EMAIL" >&2
    exit 1
fi

STATUS="$(psql_cmd -t -A -v uid="$USER_ID" <<'SQL'
SELECT 'activo='||is_active||' bloqueado='||blocked||' mfa='||mfa_enabled||' mfa_locked='||mfa_locked
  FROM auth.app_user WHERE id = :'uid';
SQL
)"
echo "Usuario encontrado (ID: $USER_ID) — $STATUS"

if [ "$ASSUME_YES" -ne 1 ]; then
    printf '¿Resetear el MFA de %s? [s/N] ' "$EMAIL"
    read -r answer
    case "$answer" in
        s|S|si|Si|sí|Sí|y|Y|yes|YES) ;;
        *) echo "Cancelado."; exit 0 ;;
    esac
fi

psql_cmd -v uid="$USER_ID" -v email="$EMAIL" <<'SQL'
BEGIN;

UPDATE auth.app_user
   SET mfa_enabled = false,
       mfa_secret = NULL,
       mfa_locked = false,
       mfa_failed_attempts = 0,
       mfa_enrolled_at = NULL,
       tokens_valid_from = now(),
       updated_at = now()
 WHERE id = :'uid';

-- Los códigos de recuperación pendientes pertenecían al autenticador anterior:
-- se invalidan para que no puedan desactivar el MFA nuevo.
UPDATE auth.mfa_recovery_code
   SET used_at = now()
 WHERE user_id = :'uid' AND used_at IS NULL;

UPDATE auth.auth_session
   SET revoked = true
 WHERE user_id = :'uid' AND revoked = false;

INSERT INTO auth.audit_event (id, user_id, email, full_name, event_type, entity_type, entity_id,
                              payload, before_value, after_value, created_at)
SELECT gen_random_uuid(), u.id, u.email, u.full_name, 'MFA_RESET_ADMIN', 'USER', u.id::text,
       'Reset de MFA por consola (scripts/reset-mfa-user.sh)',
       '{}', '{"mfaEnabled":false,"mfaLocked":false}', now()
  FROM auth.app_user u
 WHERE u.id = :'uid';

COMMIT;
SQL

echo "✅ MFA reiniciado para $EMAIL"
echo "   - Secreto eliminado y MFA deshabilitado/desbloqueado"
echo "   - Códigos de recuperación pendientes invalidados"
echo "   - Sesiones revocadas"
echo "   - En su próximo login se pedirá configurar el autenticador (428)"
