# Aircargo — Production Readiness Checklist

Checklist consolidado para go-live. Marcar cada ítem antes de declarar producción lista.

## 1. Infraestructura base
- [ ] DNS apunta al host/ingress y resuelve (A/AAAA + CNAME para www)
- [ ] TLS válido (Let's Encrypt / ACM) — `curl -sI https://app.example.com` devuelve HSTS
- [ ] Firewall: solo 80/443 expuestos al público; 5432/5672/9090/3000 solo internos o tunnel
- [ ] Postgres 16+ corriendo con `max_connections=150`, backups diarios activos
- [ ] RabbitMQ 4.0+ corriendo con plugin `rabbitmq_prometheus`, DLQ configurada
- [ ] Swap configurado (t2-small: 4 GB) y `vm.swappiness=10`
- [ ] NTP sincronizado (JWT/MFA dependen de tiempo correcto)

## 2. Secretos
- [ ] `.env` creado desde `.env.production.example` con valores reales
- [ ] `JWT_SECRET` generado con `openssl rand -base64 64` (min 32 chars)
- [ ] `POSTGRES_PASSWORD`, `RABBITMQ_PASSWORD` fuertes (min 24 chars)
- [ ] `APP_ENCRYPTION_KEY` generado con `openssl rand -base64 32`
- [ ] `COOKIE_SECURE=true`
- [ ] `MFA_RESET_ON_STARTUP=false` (producción)
- [ ] `MAIL_ENABLED=true` con SMTP real configurado
- [ ] `.env` con permisos `600` (`chmod 600 .env`) y NO committeado
- [ ] (k8s) External Secrets Operator sincronizando desde AWS SM/Vault
- [ ] Plan de rotación documentado (`deploy/SECRETS_ROTATION.md`) y probado

## 3. Servicios (10/10 UP)
- [ ] `./start-all.sh` (o systemd) arranca los 10 servicios
- [ ] Health checks 200 en 8080 + 9092-9100: `./scripts/smoke-e2e.sh`
- [ ] Gateway enruta correctamente (`/api/flights/list` → 200 con token)
- [ ] RabbitMQ: 7 colas con 1 consumidor cada una (`aircargo.notifications`, `aircargo.booking.receipt-sync`, `aircargo.mawb.receipt-status`, `aircargo.loadplanning.invalidate`, `aircargo.uld.mawb-sync`, `aircargo.auth.audit-log`)
- [ ] Logs sin ERROR-level tras arranque completo
- [ ] Watchdog timer activo (`systemctl --user status aircargo-watchdog.timer`)

## 4. Backups
- [ ] `scripts/db-backup.sh` probado manualmente → dump válido
- [ ] systemd timer `aircargo-backup.timer` activo (diario 02:00)
- [ ] Restore probado en BD temporal (`scripts/db-restore.sh --file ...`)
- [ ] Copia offsite configurada (`BACKUP_OFFSITE_TARGET=s3:...` o rsync/rclone)
- [ ] Retención configurada (`BACKUP_KEEP_DAYS=30`)

## 5. Observabilidad
- [ ] Prometheus scrapeando los 10 servicios (`/actuator/prometheus` → 200)
- [ ] Grafana dashboard "Aircargo overview" cargado (16 paneles)
- [ ] Alertas configuradas (`prometheus-alerts.yml` montado como rule_files)
- [ ] node-exporter exponiendo métricas de host
- [ ] Fluent Bit agregando logs (`docker-compose.logging.yml`)
- [ ] Logs rotados (10 MB/archivo, 14 días, cap 200 MB)

## 6. Seguridad (edge + app)
- [ ] HTTPS con HSTS preload (max-age 63072000)
- [ ] CSP, X-Frame-Options DENY, X-Content-Type-Options nosniff
- [ ] Rate limiting: 30 r/s general, 5 r/s en /api/auth/login
- [ ] WAF-lite activo (bloqueo de .php/.env/.git/wp-admin)
- [ ] Body size limit 50m (evidencias base64)
- [ ] Cookies httpOnly + SameSite=Lax + Secure
- [ ] MFA obligatorio activo (app.mfa.mandatory=true)
- [ ] APP_MFA_MANDATORY=true, MFA_RESET_ON_STARTUP=false
- [ ] ModSecurity/Cloudflare WAF (opcional pero recomendado)

## 7. CDN (opcional pero recomendado)
- [ ] Cloudflare/CloudFront delante del origen
- [ ] `/assets/*` cacheado 1 año (immutable)
- [ ] `/api/*` NO cacheado (Bypass)
- [ ] Brotli + HTTP/3 activos
- [ ] Verificado: `cf-cache-status: HIT` en assets, `DYNAMIC/BYPASS` en API

## 8. Validación funcional
- [ ] Login con usuario real → token + cookies
- [ ] MFA enrolamiento forzado funciona
- [ ] CRUD de vuelos/MAWBs/bookings/recibos/ULDs end-to-end
- [ ] Escaneo de códigos de barras (ZBar WASM)
- [ ] Export PDF/Excel de recibos
- [ ] Impresión de etiquetas (ZPL + PDF)
- [ ] Notificaciones por email (si MAIL_ENABLED)
- [ ] Auditoría: eventos visibles en Seguridad
- [ ] `./scripts/smoke-e2e.sh` → 22/22 PASS

## 9. Legal / Compliance
- [ ] Política de privacidad publicada (`/privacy`) con datos reales (razón social, RNC, contacto)
- [ ] DPA firmado con clientes
- [ ] Cookies/consentimiento según ley aplicable (RD 172-13 / state laws US)
- [ ] Retención de auditoría configurada (24 meses default)

## 10. Performance / Load
- [ ] Prueba de carga con `scripts/load-test.sh` (k6) — verificar p95 < 500ms
- [ ] Sin memory leaks tras 1h de carga sostenida
- [ ] Connection pool sin exhaustión (leak-detection-threshold 30s)

## 11. Documentación
- [ ] README actualizado con instrucciones de deploy
- [ ] Runbooks de operación (`deploy/runbooks/OPERATIONAL_RUNBOOKS.md`)
- [ ] Procedimiento de rollback probado (`scripts/rollback.sh`)
- [ ] Contactos de emergencia documentados

## Comandos de verificación rápida
```bash
# Infra
docker compose -f docker/docker-compose.infrastructure.yml -f docker/docker-compose.production.yml config
# Servicios
./scripts/smoke-e2e.sh
# Backups
./scripts/db-backup.sh manual && ls -lh ~/aircargo-backups/
# Nginx
sudo nginx -t && sudo systemctl reload nginx
# Systemd
systemctl --user list-units 'aircargo-*' --no-pager
# Watchdog
systemctl --user status aircargo-watchdog.timer
```