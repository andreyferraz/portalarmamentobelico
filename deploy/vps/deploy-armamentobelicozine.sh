#!/usr/bin/env bash
set -euo pipefail
umask 027

export PATH="/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"

if [[ "$(id -u)" -ne 0 ]]; then
  echo "ERRO: Este script deve ser executado como root (via sudo)." >&2
  exit 1
fi

if [[ $# -ne 0 ]]; then
  echo "ERRO: Este script não aceita argumentos." >&2
  exit 2
fi

readonly STAGING_DIR="/home/deploy/staging"
readonly APP_DIR="/var/www/armamentobelicozine.com"
readonly JAR_NAME="portalarmamentobelico-0.0.1-SNAPSHOT.jar"
readonly STAGED_JAR="${STAGING_DIR}/${JAR_NAME}"
readonly STAGED_SHA="${STAGING_DIR}/${JAR_NAME}.sha256"
readonly TARGET_JAR="${APP_DIR}/${JAR_NAME}"
readonly BACKUP_JAR="${APP_DIR}/${JAR_NAME}.bak"
readonly TMP_JAR="${APP_DIR}/.${JAR_NAME}.new"
readonly LOCK_FILE="/var/lock/deploy-armamentobelicozine.lock"
readonly SERVICE_NAME="armamentobelicozine.service"
readonly APP_GROUP="armamento"
readonly HEALTH_URL="http://127.0.0.1:8093/"
readonly HEALTH_MAX_ATTEMPTS=30
readonly HEALTH_INTERVAL_SECONDS=2
readonly ROLLBACK_MAX_ATTEMPTS=15

exec 9>"$LOCK_FILE"
if ! flock -n 9; then
  echo "ERRO: Outro deploy já está em andamento." >&2
  exit 1
fi

cleanup() {
  rm -f "$TMP_JAR"
}
trap cleanup EXIT

if [[ ! -d "$STAGING_DIR" || -L "$STAGING_DIR" ]]; then
  echo "ERRO: Diretório de staging inválido: ${STAGING_DIR}" >&2
  exit 1
fi

if [[ ! -d "$APP_DIR" || -L "$APP_DIR" ]]; then
  echo "ERRO: Diretório da aplicação inválido: ${APP_DIR}" >&2
  exit 1
fi

if [[ ! -f "$STAGED_JAR" || -L "$STAGED_JAR" || ! -s "$STAGED_JAR" ]]; then
  echo "ERRO: JAR de staging ausente, vazio ou inválido: ${STAGED_JAR}" >&2
  exit 1
fi

if [[ ! -f "$STAGED_SHA" || -L "$STAGED_SHA" || ! -s "$STAGED_SHA" ]]; then
  echo "ERRO: Arquivo SHA-256 ausente ou inválido: ${STAGED_SHA}" >&2
  exit 1
fi

EXPECTED_SHA="$(awk 'NR==1 {print tolower($1)}' "$STAGED_SHA")"
if [[ ! "$EXPECTED_SHA" =~ ^[0-9a-f]{64}$ ]]; then
  echo "ERRO: Formato de hash SHA-256 inválido em ${STAGED_SHA}." >&2
  exit 1
fi

# Copia primeiro para o diretório destino (protegido contra escrita de 'deploy') antes de validar
install -o root -g "$APP_GROUP" -m 0640 "$STAGED_JAR" "$TMP_JAR"
rm -f "$STAGED_JAR" "$STAGED_SHA"

ACTUAL_SHA="$(sha256sum "$TMP_JAR" | awk '{print tolower($1)}')"
if [[ "$ACTUAL_SHA" != "$EXPECTED_SHA" ]]; then
  echo "ERRO: Checksum SHA-256 divergente (esperado=${EXPECTED_SHA}, obtido=${ACTUAL_SHA})." >&2
  exit 1
fi

MAGIC_HEX="$(od -An -tx1 -N4 "$TMP_JAR" | tr -d ' \n\r\t')"
if [[ "$MAGIC_HEX" != "504b0304" ]]; then
  echo "ERRO: O artefato enviado não possui cabeçalho ZIP/JAR válido." >&2
  exit 1
fi

HAD_BACKUP=0
if [[ -f "$TARGET_JAR" && ! -L "$TARGET_JAR" ]]; then
  install -o root -g "$APP_GROUP" -m 0640 "$TARGET_JAR" "$BACKUP_JAR"
  HAD_BACKUP=1
fi

mv -f "$TMP_JAR" "$TARGET_JAR"

wait_for_health() {
  local max_attempts="$1"
  local attempt
  for ((attempt = 1; attempt <= max_attempts; attempt++)); do
    if systemctl is-failed --quiet "$SERVICE_NAME"; then
      echo "ERRO: Serviço ${SERVICE_NAME} entrou em estado failed." >&2
      return 1
    fi
    if systemctl is-active --quiet "$SERVICE_NAME" \
      && curl -fsS --max-time 3 -o /dev/null "$HEALTH_URL"; then
      return 0
    fi
    sleep "$HEALTH_INTERVAL_SECONDS"
  done
  return 1
}

echo "Reiniciando ${SERVICE_NAME}..."
if systemctl restart "$SERVICE_NAME" && wait_for_health "$HEALTH_MAX_ATTEMPTS"; then
  echo "Deploy concluído com sucesso: ${HEALTH_URL} respondeu HTTP 200 (SHA-256: ${ACTUAL_SHA})."
  exit 0
fi

echo "ERRO: Falha no health check em ${HEALTH_URL}. Últimos logs de ${SERVICE_NAME}:" >&2
journalctl -u "$SERVICE_NAME" -n 40 --no-pager >&2 || true

if [[ "$HAD_BACKUP" -eq 1 && -f "$BACKUP_JAR" && ! -L "$BACKUP_JAR" ]]; then
  echo "Iniciando rollback para a versão anterior..." >&2
  mv -f "$BACKUP_JAR" "$TARGET_JAR"
  chown "root:${APP_GROUP}" "$TARGET_JAR"
  chmod 0640 "$TARGET_JAR"
  if systemctl restart "$SERVICE_NAME" && wait_for_health "$ROLLBACK_MAX_ATTEMPTS"; then
    echo "Rollback concluído: versão anterior voltou a responder em ${HEALTH_URL}." >&2
  else
    echo "CRÍTICO: Rollback também falhou ao subir ${SERVICE_NAME}." >&2
  fi
else
  echo "Nenhum JAR anterior disponível para rollback (primeiro deploy)." >&2
fi

exit 1
