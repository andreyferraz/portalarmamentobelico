# Guia de Deploy em Produção (GitHub Actions → VPS AlmaLinux 9)

Este guia reúne o setup único na VPS (`www.armamentobelicozine.com`, AlmaLinux 9), os Secrets do GitHub Actions, a ativação do proxy Nginx e o procedimento seguro de migração do banco SQLite e uploads locais.

---

## 1. Setup Único na VPS (executar como `root`)

### 1.1 Dependência do `cwebp` (obrigatória para upload de imagens)
O `FileUploadService` converte imagens enviadas para WebP usando `cwebp`:

```bash
dnf install -y libwebp-tools
cwebp -version
```

### 1.2 Diretórios fora de `public_html` e permissões
Garanta que o banco SQLite e os uploads fiquem em `/var/lib/armamentobelicozine-app/` (dono `armamento`), e que `/var/www/armamentobelicozine.com` permita leitura/execução ao grupo `armamento` sem permitir que o processo da aplicação sobrescreva o próprio JAR:

```bash
install -d -o armamento -g armamento -m 0750 /var/lib/armamentobelicozine-app
install -d -o armamento -g armamento -m 0750 /var/lib/armamentobelicozine-app/uploads
chgrp armamento /var/www/armamentobelicozine.com
chmod 0750 /var/www/armamentobelicozine.com
```

### 1.3 Variáveis de ambiente em `/etc/armamentobelicozine.env`
Edite `/etc/armamentobelicozine.env` mantendo `chown root:armamento` e `chmod 0640`.
`APP_SECURITY_ADMIN_PASSWORD` é **obrigatória** (mínimo 12 caracteres, sem espaços nas pontas); sem ela a aplicação aborta o start.

```env
SPRING_DATASOURCE_URL=jdbc:sqlite:/var/lib/armamentobelicozine-app/armamentobelicozine.db
UPLOAD_DIR=/var/lib/armamentobelicozine-app/uploads
APP_FORWARD_HEADERS_STRATEGY=web-server
APP_SECURITY_ADMIN_USERNAME=admin
APP_SECURITY_ADMIN_PASSWORD=<GERAR_SENHA_FORTE_MIN_12_CHARS>
```

Sugestão para gerar uma senha forte:

```bash
openssl rand -base64 24
```

Aplicar permissões seguras no arquivo `.env`:

```bash
chown root:armamento /etc/armamentobelicozine.env
chmod 0640 /etc/armamentobelicozine.env
```

### 1.4 Usuário dedicado `deploy`, script de deploy e `sudoers`
1. Crie o usuário `deploy` e as pastas `.ssh` e `staging`:

```bash
id -u deploy >/dev/null 2>&1 || useradd -m -s /bin/bash deploy
install -d -o deploy -g deploy -m 0700 /home/deploy/.ssh
install -d -o deploy -g deploy -m 0700 /home/deploy/staging
```

2. Na sua máquina local, gere um par de chaves Ed25519 exclusivo para o GitHub Actions:

```bash
ssh-keygen -t ed25519 -C "github-actions-armamentobelicozine" -f ~/.ssh/id_ed25519_armamento_deploy -N ""
```

3. Na VPS, adicione a chave **pública** (`.pub`) em `/home/deploy/.ssh/authorized_keys` com restrições de forwarding:

```bash
cat <<'EOF' > /home/deploy/.ssh/authorized_keys
no-port-forwarding,no-X11-forwarding,no-agent-forwarding <CONTEUDO_DE_id_ed25519_armamento_deploy.pub>
EOF
chown deploy:deploy /home/deploy/.ssh/authorized_keys
chmod 0600 /home/deploy/.ssh/authorized_keys
```

4. Instale o script [deploy-armamentobelicozine.sh](../deploy/vps/deploy-armamentobelicozine.sh) em `/usr/local/sbin/deploy-armamentobelicozine.sh`:

```bash
chown root:root /usr/local/sbin/deploy-armamentobelicozine.sh
chmod 0750 /usr/local/sbin/deploy-armamentobelicozine.sh
```

5. Crie a regra de `sudo` restrita exclusivamente a esse script:

```bash
cat <<'EOF' > /etc/sudoers.d/deploy-armamentobelicozine
Defaults:deploy !requiretty
deploy ALL=(root) NOPASSWD: /usr/local/sbin/deploy-armamentobelicozine.sh
EOF
chmod 0440 /etc/sudoers.d/deploy-armamentobelicozine
visudo -cf /etc/sudoers.d/deploy-armamentobelicozine
```

### 1.5 Conferências no Nginx staged e SELinux (AlmaLinux 9)
Antes de ativar `/root/armamentobelicozine-proxy.conf.staged`, confira:
- `client_max_body_size 32m;` no `server`/`location` (o Spring Boot aceita até `30MB` por requisição e `10MB` por arquivo; o padrão do Nginx é `1m`).
- Headers de proxy reverso configurados (necessários para `APP_FORWARD_HEADERS_STRATEGY=web-server`, cookie `Secure` e rate-limit por IP real):
  ```nginx
  proxy_set_header Host $host;
  proxy_set_header X-Real-IP $remote_addr;
  proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
  proxy_set_header X-Forwarded-Proto $scheme;
  proxy_set_header X-Forwarded-Host $host;
  ```
- SELinux permitindo proxy local do Nginx para `127.0.0.1:8093`:
  ```bash
  getsebool httpd_can_network_connect
  # Se estiver off:
  setsebool -P httpd_can_network_connect 1
  ```

---

## 2. GitHub Secrets (`Settings → Secrets and variables → Actions`)

Cadastre os 5 secrets no repositório:

| Secret | Valor |
| --- | --- |
| `VPS_HOST` | `31.97.161.238` (ou `srv862211.hstgr.cloud`, igual ao usado no `ssh-keyscan`) |
| `VPS_PORT` | `22` (ou a porta SSH da VPS) |
| `VPS_USER` | `deploy` |
| `VPS_SSH_KEY` | Conteúdo completo da chave **privada** `~/.ssh/id_ed25519_armamento_deploy` |
| `VPS_SSH_KNOWN_HOSTS` | Saída de `ssh-keyscan -p 22 -H 31.97.161.238` (valide o fingerprint na VPS com `ssh-keygen -lf /etc/ssh/ssh_host_ed25519_key.pub`) |

> Após salvar `VPS_SSH_KEY` no GitHub, você pode apagar a chave privada local (`rm ~/.ssh/id_ed25519_armamento_deploy`) para mantê-la apenas no GitHub Secrets.

---

## 3. Primeiro Deploy e Ativação do Proxy Nginx

1. Faça `git push origin main` (ou dispare **CI & Deploy to VPS** manualmente em *Actions → workflow_dispatch*).
2. Confirme que os jobs **Build & Test (Java 21)** e **Deploy to AlmaLinux VPS** finalizaram verdes (o script da VPS valida `HTTP 200` em `http://127.0.0.1:8093/`).
3. Na VPS (como `root`), habilite o serviço no boot e ative o proxy Nginx staged:

```bash
curl -I http://127.0.0.1:8093/
systemctl enable armamentobelicozine.service
cp /root/armamentobelicozine-proxy.conf.staged /etc/nginx/conf.d/armamentobelicozine.com.conf
nginx -t && systemctl reload nginx
```

4. Valide `https://www.armamentobelicozine.com` (páginas públicas, login em `/admin` e upload de uma imagem).

---

## 4. Migração Manual Segura do SQLite e Uploads Locais

Como a aplicação usa SQLite em modo **WAL**, sempre consolide o WAL com o app local parado antes de copiar o banco.

### 4.1 Na máquina local
1. Pare qualquer instância local da aplicação.
2. Consolide o WAL e verifique integridade do banco:

```bash
sqlite3 armamentobelico.db "PRAGMA wal_checkpoint(TRUNCATE);"
sqlite3 armamentobelico.db "PRAGMA integrity_check;"
```

3. Envie o banco e os uploads para uma pasta temporária na VPS (como `root`):

```bash
ssh root@31.97.161.238 "mkdir -p /tmp/migracao-abz/uploads"
scp armamentobelico.db root@31.97.161.238:/tmp/migracao-abz/armamentobelico.db
scp armamentobelico-uploads/*.webp root@31.97.161.238:/tmp/migracao-abz/uploads/
```

### 4.2 Na VPS (como `root`)
```bash
systemctl stop armamentobelicozine.service

# Backup do banco atual (se existir)
if [ -f /var/lib/armamentobelicozine-app/armamentobelicozine.db ]; then
  cp -p /var/lib/armamentobelicozine-app/armamentobelicozine.db \
    /var/lib/armamentobelicozine-app/armamentobelicozine.db.pre-migracao
fi

# Remove resíduos WAL/SHM antigos antes de substituir o .db
rm -f /var/lib/armamentobelicozine-app/armamentobelicozine.db-wal \
      /var/lib/armamentobelicozine-app/armamentobelicozine.db-shm

# Instala banco e uploads com dono/permissões corretas
install -o armamento -g armamento -m 0640 /tmp/migracao-abz/armamentobelico.db \
  /var/lib/armamentobelicozine-app/armamentobelicozine.db
cp -f /tmp/migracao-abz/uploads/*.webp /var/lib/armamentobelicozine-app/uploads/
chown -R armamento:armamento /var/lib/armamentobelicozine-app/uploads
chmod 0750 /var/lib/armamentobelicozine-app /var/lib/armamentobelicozine-app/uploads
chmod 0640 /var/lib/armamentobelicozine-app/uploads/*.webp

rm -rf /tmp/migracao-abz

systemctl start armamentobelicozine.service
systemctl status armamentobelicozine.service --no-pager
curl -I http://127.0.0.1:8093/
```

> **Segurança automática da credencial admin:** no restart após a migração, o `SecurityConfig` sincroniza automaticamente o usuário/senha do banco migrado com `APP_SECURITY_ADMIN_USERNAME` e `APP_SECURITY_ADMIN_PASSWORD` de `/etc/armamentobelicozine.env`, substituindo a senha de desenvolvimento local.
