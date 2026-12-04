# Aircargo — CDN (Cloudflare / CloudFront)

La app es una SPA (Vite) + API. El CDN debe servir **assets estáticos hasheados** con cache largo y **nunca** cachear `/api/` (respuestas con JWT/PII).

## Recomendación: Cloudflare (proxy naranja) — más simple y con WAF integrado

### 1. DNS
- Apuntar `app.example.com` (y opcionalmente `api.example.com`) a la IP de la instancia EC2 con el proxy **naranja** (proxied) activado.
- SSL/TLS → **Full (strict)** (requiere cert válido en el origen; usar certbot en nginx).

### 2. Cache Rules (Rules → Cache Rules)
| Prioridad | Match | Acción |
|---|---|---|
| 1 | URI path starts with `/api/` | **Bypass cache** (no-store) |
| 2 | URI path starts with `/assets/` | **Cache Everything**, TTL 1 año, Browser TTL 1 año |
| 3 | File extension in (ico,svg,png,jpg,jpeg,gif,webp,woff,woff2,ttf,eot,wasm) | **Cache Everything**, TTL 30 días |
| 4 | default | **Standard** (respeta headers del origen) |

### 3. Performance
- **Auto Minify**: JS, CSS, HTML (opcional, Vite ya minifica; activar solo si no rompe source maps).
- **Brotli**: ON.
- **HTTP/3 (QUIC)**: ON.
- **Early Hints**: ON (mejora LCP del index.html).
- **Polish**: Lossless (optimiza imágenes sin pérdida).

### 4. Security
- **WAF**: activar Cloudflare Managed Ruleset + OWASP Core Ruleset (ver `modsecurity-aircargo.conf`).
- **Bot Fight Mode**: ON (bloquea scrapers básicos).
- **Rate Limiting Rules**: 10 req/10s en `/api/auth/login` por IP (complementa el rate limit de nginx).
- **Always Use HTTPS**: ON + HSTS (max-age 2 años, includeSubDomains, preload).
- **SSL/TLS → Full (strict)**.

### 5. Headers del origen (nginx ya los envía; Cloudflare los respeta)
- `Cache-Control: public, immutable` en `/assets/` → Cloudflare cachea 1 año.
- `Cache-Control: no-store` (o ausente) en `/api/` → Cloudflare NO cachea (regla 1 refuerza).

### Verificación
```bash
# Asset hasheado: debe devolver cf-cache-status: HIT en la segunda petición
curl -sI https://app.example.com/assets/index-ABC123.js | grep -i cf-cache-status

# API: debe devolver cf-cache-status: DYNAMIC o BYPASS
curl -sI https://app.example.com/api/health | grep -i cf-cache-status

# TLS
curl -sI https://app.example.com | grep -i "strict-transport-security"
```

## Alternativa: AWS CloudFront
Si se despliega en AWS sin Cloudflare:
- Distribution con origin = ALB/EC2 nginx.
- **Cache behaviors**: `/assets/*` → TTL 31536000s, compress; `/api/*` → TTL 0 (no cache, forward all headers/cookies).
- **WAF**: AWS WAF con Managed Rule Groups (Core Rule Set + Known Bad Inputs) asociado a la distribution.
- **Certificate**: ACM cert en us-east-1.
- **Price class**: PriceClass_100 (solo NA/EU) para t2-small.

## Lo que NO debe cachearse nunca
- `/api/auth/*` (tokens, MFA, passwords)
- `/api/users/*`, `/api/audit-logs/*` (PII)
- `/api/backup/*` (operaciones destructivas)
- Cualquier respuesta con `Set-Cookie`.