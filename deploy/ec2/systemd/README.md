# Aircargo — Systemd (EC2 native deployment)

Reemplaza `nohup`/`start-*.sh` por unidades systemd con auto-restart y watchdog.

## Instalación

```bash
cd ~/aircargo-saas
# 1. Generar las 10 unidades
./deploy/ec2/systemd/generate-units.sh

# 2. Instalar y habilitar (requiere sudo)
./deploy/ec2/systemd/generate-units.sh --install

# 3. Habilitar watchdog (reinicia servicios caídos cada 2 min)
sudo cp deploy/ec2/systemd/aircargo-watchdog.service /etc/systemd/system/
sudo cp deploy/ec2/systemd/aircargo-watchdog.timer /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now aircargo-watchdog.timer

# 4. Habilitar backup diario (user timer)
systemctl --user enable --now aircargo-backup.timer

# 5. Para que los timers de usuario corran sin sesión activa:
sudo loginctl enable-linger $USER
```

## Gestión

```bash
# Estado de todos los servicios
systemctl list-units 'aircargo-*' --no-pager

# Reiniciar un servicio
sudo systemctl restart aircargo-gateway.service

# Reiniciar todo el stack
sudo systemctl restart 'aircargo-*.service'

# Logs en tiempo real
journalctl -u aircargo-gateway.service -f
# o los archivos rotados:
tail -f ~/aircargo-logs/aircargo-gateway.log

# Watchdog
systemctl --user status aircargo-watchdog.timer
cat ~/aircargo-logs/watchdog.log
```

## Dependencias

- Postgres y RabbitMQ deben estar corriendo ANTES del stack:
  ```bash
  sudo systemctl enable --now postgresql rabbitmq-server
  ```
- El archivo `.env` debe existir en `$APP_DIR` con permisos 600.
- Los jars deben estar construidos: `mvn -o install -DskipTests`.

## Rollback

Si un deploy falla, usar `scripts/rollback.sh --emergency` (crea backup de protección + flag de auto-restore en el próximo arranque) o `scripts/rollback.sh --restore <archivo.dump>` para restauración inmediata.

## Variables de entorno (systemd)

Las unidades cargan `$APP_DIR/.env` vía `EnvironmentFile=`. Las variables más importantes:

- `JAVA_OPTS` — heap por JVM (default `-Xms256m -Xmx512m`)
- `AIRCARGO_APP_DIR` — directorio de la app (default `$HOME/aircargo-saas`)
- `AIRCARGO_USER` — usuario del servicio (default `ubuntu`)
- `JAVA_BIN` — binario java (default `/usr/bin/java`)

Override por servicio: editar la unidad generada o usar `systemctl edit aircargo-<name>.service`.