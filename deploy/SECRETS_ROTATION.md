# Aircargo — Rotación de secretos

Procedimiento para rotar cada secreto sin downtime. Aplicable a single-host (EC2) y k8s.

## Secretos y su impacto

| Secreto | Dónde se usa | Impacto de rotación |
|---|---|---|
| `JWT_SECRET` | Todos los servicios (firma/verificación JWT) | **Invalida TODAS las sesiones activas** (access + refresh). Usuarios deben re-loguearse. Rotar solo si se sospecha compromiso. |
| `APP_ENCRYPTION_KEY` | auth-service, warehouse-service (AES-256-GCM) | **Cifra datos en reposo**. Rotar requiere re-cifrar todos los valores (`mfaSecret`, cédulas, firmas). Script de migración pendiente; NO rotar sin plan. |
| `POSTGRES_PASSWORD` | Todos los servicios con BD | Requiere ALTER USER en Postgres + actualizar .env/Secret + reiniciar servicios. |
| `RABBITMQ_PASSWORD` | Todos los servicios AMQP | Requiere cambio en RabbitMQ + .env/Secret + reiniciar. |
| `MAIL_PASS` | notification-service | Solo reiniciar notification-service. |
| `SUPERSET_SECRET_KEY` | Superset (BI) | Invalida sesiones de Superset. |
| `BI_READER_PASSWORD` | Postgres rol `bi_reader` | ALTER ROLE + actualizar .env/Secret de Superset/BI tools. |
| `GRAFANA_ADMIN_PASSWORD` | Grafana | Cambiar en UI o reprovisionar. |

## Procedimiento estándar (single-host EC2)

### 1. JWT_SECRET (rotación de emergencia)
```bash
# 1. Generar nuevo secret
NEW=$(openssl rand -base64 64)
# 2. Actualizar .env
sed -i "s|^JWT_SECRET=.*|JWT_SECRET=$NEW|" ~/.aircargo-saas/.env
# 3. Reiniciar todos los servicios (invalida sesiones)
sudo systemctl restart 'aircargo-*.service'
# 4. Verificar login nuevo
curl -s -X POST https://app.example.com/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@aircargo.com","password":"..."}' | jq .
```
**Efecto**: todos los usuarios pierden sesión. Comunicar mantenimiento.

### 2. POSTGRES_PASSWORD
```bash
# 1. Cambiar en Postgres
sudo -u postgres psql -c "ALTER USER aircargo_user WITH PASSWORD 'NEW_PASS';"
# 2. Actualizar .env
sed -i "s|^POSTGRES_PASSWORD=.*|POSTGRES_PASSWORD=NEW_PASS|" ~/.aircargo-saas/.env
# 3. Reiniciar servicios con BD
sudo systemctl restart aircargo-{auth,flight,booking,mawb,warehouse,uld,audit-reports}-service.service
```

### 3. RABBITMQ_PASSWORD
```bash
# 1. Cambiar en RabbitMQ
sudo rabbitmqctl change_password aircargo NEW_PASS
# 2. Actualizar .env
sed -i "s|^RABBITMQ_PASSWORD=.*|RABBITMQ_PASSWORD=NEW_PASS|" ~/.aircargo-saas/.env
# 3. Reiniciar todos los servicios
sudo systemctl restart 'aircargo-*.service'
```

### 4. APP_ENCRYPTION_KEY (CUIDADO)
**NO rotar sin plan de re-cifrado.** Los datos cifrados (MFA secrets, cédulas, firmas) quedarán ilegibles.
Plan futuro: script que lee todos los campos cifrados con la key vieja, re-cifra con la nueva y actualiza en una transacción. Hasta entonces, tratar la key como inmutable.

### 5. Rotación programada (cron)
Para rotación automática de JWT_SECRET (no recomendado sin notificar a usuarios), usar un cron que:
1. Genera nuevo secret.
2. Lo escribe en AWS Secrets Manager / Vault.
3. External Secrets Operator lo sincroniza a k8s Secret.
4. Rolling restart de los pods (k8s maneja el rollout).

## Procedimiento k8s (con External Secrets Operator)
```bash
# 1. Actualizar el secreto en AWS Secrets Manager
aws secretsmanager put-secret-value \
  --secret-id aircargo/production/secrets \
  --secret-string '{"jwt_secret":"NEW","postgres_password":"..."}'

# 2. Forzar sync inmediato
kubectl annotate externalsecret aircargo-secrets -n aircargo \
  force-sync=$(date +%s) --overwrite

# 3. Rolling restart (k8s maneja el rollout)
kubectl rollout restart deployment -n aircargo
```

## Checklist post-rotación
- [ ] Login funciona con el nuevo secret
- [ ] Servicios arrancan sin errores de auth
- [ ] Logs sin `JWT signature does not match` ni `invalid key`
- [ ] (Si rotaste POSTGRES/RABBITMQ) Health checks 200 en todos los servicios
- [ ] Actualizar `.env` en la máquina de desarrollo si corresponde
- [ ] Documentar la rotación en el runbook de operaciones

## Frecuencia recomendada
- JWT_SECRET: solo ante sospecha de compromiso (invalida sesiones).
- POSTGRES/RABBITMQ/MAIL: cada 90 días o ante compromiso.
- APP_ENCRYPTION_KEY: nunca (requiere re-cifrado).
- BI_READER/GRAFANA/SUPERSET: cada 90 días.