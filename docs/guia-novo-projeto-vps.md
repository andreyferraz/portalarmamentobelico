# Playbook: Publicar um Novo Projeto (Local → GitHub Actions → VPS AlmaLinux 9)

Guia reutilizável com tudo que precisa ser feito **localmente**, na **VPS** e no **GitHub** sempre que você for publicar um novo projeto Spring Boot (Java 21 + JAR executável + Nginx + systemd) na mesma VPS.

---

## 0. Defina as Variáveis do Novo Projeto

Antes de começar, escolha e anote os valores abaixo (substitua nos comandos deste guia):

| Placeholder | Exemplo | Observação |
| --- | --- | --- |
| `<APP>` | `meuprojeto` | Identificador curto (sem espaços/acentos), usado em serviço, `.env`, script e pastas |
| `<APP_USER>` | `meuprojeto` | Usuário Linux dedicado (sem login) que executa o processo Java |
| `<DOMINIO>` | `meuprojeto.com` | Domínio principal no Nginx (e `www.<DOMINIO>`) |
| `<PORTA>` | `8094` | Porta livre em `127.0.0.1` (nunca reutilizar porta de outro app ou reservada no Nginx) |
| `<JAR_NAME>` | `meuprojeto-0.0.1-SNAPSHOT.jar` | Nome exato `<artifactId>-<version>.jar` gerado pelo Maven |
| `<VPS_HOST>` | `IP_OU_HOSTNAME_DA_VPS` | Mesmo valor usado no `ssh-keyscan` e no secret `VPS_HOST` |
| `<VPS_PORT>` | `22` | Porta SSH da VPS |

---

## 1. Preparação Local (no Repositório do Novo Projeto)

### 1.1 Externalizar configurações sensíveis e de ambiente (`application.properties`)
Nunca fixe senhas, caminhos absolutos da VPS ou segredos no repositório. Use placeholders com defaults seguros para desenvolvimento local:

```properties
spring.application.name=<APP>

# Banco (ex.: SQLite)
spring.datasource.url=${SPRING_DATASOURCE_URL:jdbc:sqlite:<APP>.db}
spring.datasource.driver-class-name=org.sqlite.JDBC

# Uploads (fora do diretório público em produção)
upload.dir=${UPLOAD_DIR:${user.dir}/<APP>-uploads}

# Credenciais / segredos sempre via variável de ambiente
app.security.admin.username=${APP_SECURITY_ADMIN_USERNAME:admin}
app.security.admin.password=${APP_SECURITY_ADMIN_PASSWORD:}

# Proxy reverso Nginx (em produção defina APP_FORWARD_HEADERS_STRATEGY=web-server)
server.request.header.forwarded.strategy=${APP_FORWARD_HEADERS_STRATEGY:none}
server.tomcat.remoteip.internal-proxies=${APP_TRUSTED_PROXIES:127.0.0.0/8, ::1/128}

# Hardening de sessão e erros em produção
# Em dev local via HTTP sem TLS, defina APP_SESSION_COOKIE_SECURE=false no ./config/application.properties
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.same-site=lax
server.servlet.session.cookie.secure=${APP_SESSION_COOKIE_SECURE:true}
server.error.include-stacktrace=never
server.error.include-message=never
server.error.include-binding-errors=never
server.error.include-exception=false
```

### 1.2 Proteger dados locais no `.gitignore`
Garanta que arquivos sensíveis, banco local e uploads **nunca** entrem no Git (evita vazar segredos e impede que futuros deploys sobrescrevam dados de produção):

```gitignore
target/
/config/
.env
src/main/resources/application-*.properties
*.db
*.db-wal
*.db-shm
<APP>-uploads/
```

### 1.3 Validar build, nome do JAR e testes localmente
Confira `artifactId` e `version` no `pom.xml` (e a dependência `org.xerial:sqlite-jdbc`, se usar SQLite), depois valide o pacote:

```bash
./mvnw -B clean verify
ls -lh target/<JAR_NAME>
```

### 1.4 Criar o script de deploy da VPS (`deploy/vps/deploy-<APP>.sh`)
Copie o modelo de [deploy-armamentobelicozine.sh](../deploy/vps/deploy-armamentobelicozine.sh) para `deploy/vps/deploy-<APP>.sh` no novo repositório e ajuste apenas o cabeçalho de constantes:

```bash
readonly STAGING_DIR="/home/deploy/staging/<APP>"
readonly APP_DIR="/var/www/<DOMINIO>"
readonly JAR_NAME="<JAR_NAME>"
readonly LOCK_FILE="/var/lock/deploy-<APP>.lock"
readonly SERVICE_NAME="<APP>.service"
readonly APP_GROUP="<APP_USER>"
readonly HEALTH_URL="http://127.0.0.1:<PORTA>/"
```

> Usar uma subpasta `/home/deploy/staging/<APP>` por projeto evita conflito quando vários projetos compartilham o mesmo usuário `deploy`.

### 1.5 Criar o workflow do GitHub Actions (`.github/workflows/deploy.yml`)
Copie [.github/workflows/deploy.yml](../.github/workflows/deploy.yml) para o novo repositório e atualize:
1. O nome do JAR (`<JAR_NAME>`) na geração do `.sha256`, no `upload-artifact` e no `scp`.
2. O destino do `scp` para `"${VPS_USER}@${VPS_HOST}:staging/<APP>/"`.
3. O comando remoto SSH para `"sudo /usr/local/sbin/deploy-<APP>.sh"`.
4. Dependências extras de teste no job `build-and-test` (ex.: instalar `webp` somente se o projeto usar `cwebp`).
5. O `concurrency.group` (ex.: `deploy-<APP>-production`).

### 1.6 Gerar par de chaves SSH exclusivo para este repositório
Na sua máquina local, gere uma chave dedicada (sem passphrase) para o GitHub Actions desse projeto:

```bash
ssh-keygen -t ed25519 -C "github-actions-<APP>" -f ~/.ssh/id_ed25519_<APP>_deploy -N ""
```

- **Chave pública** (`~/.ssh/id_ed25519_<APP>_deploy.pub`): vai para a VPS (Seção 2.6).
- **Chave privada** (`~/.ssh/id_ed25519_<APP>_deploy`): vai para o secret `VPS_SSH_KEY` no GitHub (Seção 3).

---

## 2. Setup Único na VPS (executar como `root`)

### 2.1 Pré-requisitos globais da VPS (conferir uma vez)
Se for a mesma VPS já configurada, apenas confirme que continuam ativos:

```bash
java -version                    # OpenJDK 21
nginx -v                         # Nginx instalado
id deploy                        # Usuário deploy existe
getsebool httpd_can_network_connect  # Se SELinux ativo, deve estar "on" (setsebool -P httpd_can_network_connect 1)
# Se o novo app converter imagens WebP:
cwebp -version                   # Caso falte: dnf install -y libwebp-tools
```

> Se for uma VPS nova, crie o usuário `deploy`:
> ```bash
> useradd -m -s /bin/bash deploy
> install -d -o deploy -g deploy -m 0700 /home/deploy/.ssh
> install -d -o deploy -g deploy -m 0700 /home/deploy/staging
> ```

### 2.2 Escolher e confirmar uma porta livre
Verifique portas em uso no sistema e referenciadas no Nginx antes de escolher `<PORTA>`:

```bash
ss -tlnp | grep 127.0.0.1
grep -rn "127.0.0.1:" /etc/nginx/conf.d/
```

### 2.3 Criar usuário da aplicação e diretórios isolados
Mantenha banco e uploads **fora** de `public_html`, e dê ao app apenas permissão de leitura/execução no diretório do JAR (sem poder sobrescrever o próprio JAR):

```bash
id -u <APP_USER> >/dev/null 2>&1 || useradd --system --no-create-home --shell /sbin/nologin <APP_USER>

install -d -o root -g <APP_USER> -m 0750 /var/www/<DOMINIO>
install -d -o <APP_USER> -g <APP_USER> -m 0750 /var/lib/<APP>-app
install -d -o <APP_USER> -g <APP_USER> -m 0750 /var/lib/<APP>-app/uploads
install -d -o deploy -g deploy -m 0700 /home/deploy/staging/<APP>
```

### 2.4 Criar arquivo de variáveis de ambiente (`/etc/<APP>.env`)
Gere senhas fortes com `openssl rand -base64 24` e crie o arquivo com acesso restrito (`root:<APP_USER>`, `0640`):

```bash
cat <<'EOF' > /etc/<APP>.env
SPRING_DATASOURCE_URL=jdbc:sqlite:/var/lib/<APP>-app/<APP>.db
UPLOAD_DIR=/var/lib/<APP>-app/uploads
APP_FORWARD_HEADERS_STRATEGY=web-server
APP_SECURITY_ADMIN_USERNAME=admin
APP_SECURITY_ADMIN_PASSWORD=<SENHA_FORTE_GERADA>
EOF

chown root:<APP_USER> /etc/<APP>.env
chmod 0640 /etc/<APP>.env
```

### 2.5 Criar serviço `systemd` (`/etc/systemd/system/<APP>.service`)
O serviço deve escutar **somente** em `127.0.0.1:<PORTA>` (nunca expor a porta diretamente para a internet):

```ini
[Unit]
Description=<APP> Spring Boot Application
After=network.target

[Service]
Type=simple
User=<APP_USER>
Group=<APP_USER>
WorkingDirectory=/var/www/<DOMINIO>
EnvironmentFile=/etc/<APP>.env
ExecStart=/usr/bin/java -jar /var/www/<DOMINIO>/<JAR_NAME> --server.address=127.0.0.1 --server.port=<PORTA>
Restart=on-failure
RestartSec=5
NoNewPrivileges=true
PrivateTmp=true

[Install]
WantedBy=multi-user.target
```

Recarregue o `systemd` (ainda sem iniciar, pois o JAR ainda não foi enviado):

```bash
systemctl daemon-reload
```

### 2.6 Autorizar a chave pública do novo repositório (com `>>`!)
> **Atenção:** use sempre `>>` (append) e **nunca** `>`, para não apagar as chaves de deploy de outros projetos já hospedados na VPS.

```bash
cat <<'EOF' >> /home/deploy/.ssh/authorized_keys
no-port-forwarding,no-X11-forwarding,no-agent-forwarding <CONTEUDO_DE_id_ed25519_<APP>_deploy.pub>
EOF
chown deploy:deploy /home/deploy/.ssh/authorized_keys
chmod 0600 /home/deploy/.ssh/authorized_keys
```

### 2.7 Instalar o script de deploy e regra isolada no `sudoers`
Envie `deploy/vps/deploy-<APP>.sh` para `/usr/local/sbin/deploy-<APP>.sh` na VPS e configure permissões e `sudoers`:

```bash
chown root:root /usr/local/sbin/deploy-<APP>.sh
chmod 0750 /usr/local/sbin/deploy-<APP>.sh

cat <<'EOF' > /etc/sudoers.d/deploy-<APP>
Defaults:deploy !requiretty
deploy ALL=(root) NOPASSWD: /usr/local/sbin/deploy-<APP>.sh
EOF
chmod 0440 /etc/sudoers.d/deploy-<APP>
visudo -cf /etc/sudoers.d/deploy-<APP>
```

### 2.8 Configurar Nginx + HTTPS (Let's Encrypt)
1. Aponte o DNS (`A` para `@` e `www`) do `<DOMINIO>` para o IP da VPS e emita o certificado SSL (ex.: `certbot --nginx -d <DOMINIO> -d www.<DOMINIO>`).
2. Configure o bloco `server` HTTPS em `/etc/nginx/conf.d/<DOMINIO>.conf` (ou deixe em `/root/<APP>-proxy.conf.staged` até o 1º deploy responder) com proxy para `127.0.0.1:<PORTA>`:

```nginx
client_max_body_size 32m;

location / {
    proxy_pass http://127.0.0.1:<PORTA>;
    proxy_http_version 1.1;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
    proxy_set_header X-Forwarded-Host $host;
}
```

---

## 3. Configurar Secrets no GitHub

No repositório do novo projeto, acesse **Settings → Secrets and variables → Actions → New repository secret** e crie os 5 secrets:

| Secret | Como obter |
| --- | --- |
| `VPS_HOST` | IP ou hostname da VPS (exatamente o mesmo usado no `ssh-keyscan`) |
| `VPS_PORT` | Porta SSH (normalmente `22`) |
| `VPS_USER` | `deploy` |
| `VPS_SSH_KEY` | Conteúdo completo da chave **privada** (`cat ~/.ssh/id_ed25519_<APP>_deploy`), incluindo `-----BEGIN OPENSSH PRIVATE KEY-----` até `-----END OPENSSH PRIVATE KEY-----` |
| `VPS_SSH_KNOWN_HOSTS` | Saída local de `ssh-keyscan -p <VPS_PORT> -H <VPS_HOST>` |

**Valide o fingerprint** antes de confiar no `known_hosts` (compare o hash gerado localmente com o da VPS):

```bash
# Na VPS (como root):
ssh-keygen -lf /etc/ssh/ssh_host_ed25519_key.pub
```

> Depois de salvar `VPS_SSH_KEY` no GitHub, você pode remover a chave privada local (`rm ~/.ssh/id_ed25519_<APP>_deploy`) para que ela exista apenas no GitHub Secrets.

---

## 4. Primeiro Deploy e Ativação

1. Faça `git push origin main` (ou dispare o workflow manualmente em **Actions → workflow_dispatch**).
2. Acompanhe o pipeline até os jobs **Build & Test** e **Deploy to AlmaLinux VPS** ficarem verdes.
3. Na VPS (como `root`), habilite o serviço no boot e ative o Nginx:

```bash
curl -I http://127.0.0.1:<PORTA>/
systemctl enable <APP>.service

# Se usou arquivo staged:
cp /root/<APP>-proxy.conf.staged /etc/nginx/conf.d/<DOMINIO>.conf

nginx -t && systemctl reload nginx
```

4. Valide no navegador em `https://www.<DOMINIO>`:
   - Páginas públicas carregando com HTTPS válido.
   - Login no painel admin (para consultar a senha gerada na VPS: `grep APP_SECURITY_ADMIN_ /etc/<APP>.env`).
   - Upload de arquivo/imagem (se aplicável) sendo salvo em `/var/lib/<APP>-app/uploads/`.

> A partir desse ponto, todo `commit` + `push` na `main` atualiza a produção automaticamente, preservando banco, uploads e `/etc/<APP>.env`.

---

## 5. (Opcional) Migração Inicial de Banco SQLite e Uploads Locais

Como o banco e os uploads locais ficam fora do Git, faça esta carga manual uma única vez se o projeto já tiver dados cadastrados localmente.

### 5.1 Na máquina local
Pare o app local, consolide o WAL do SQLite e transfira os arquivos:

```bash
sqlite3 <APP>.db "PRAGMA wal_checkpoint(TRUNCATE);"
sqlite3 <APP>.db "PRAGMA integrity_check;"

ssh root@<VPS_HOST> "mkdir -p /tmp/migracao-<APP>/uploads"
scp <APP>.db root@<VPS_HOST>:/tmp/migracao-<APP>/<APP>.db
scp <APP>-uploads/* root@<VPS_HOST>:/tmp/migracao-<APP>/uploads/
```

### 5.2 Na VPS (como `root`)
```bash
systemctl stop <APP>.service

if [ -f /var/lib/<APP>-app/<APP>.db ]; then
  cp -p /var/lib/<APP>-app/<APP>.db /var/lib/<APP>-app/<APP>.db.pre-migracao
fi

rm -f /var/lib/<APP>-app/<APP>.db-wal /var/lib/<APP>-app/<APP>.db-shm

install -o <APP_USER> -g <APP_USER> -m 0640 /tmp/migracao-<APP>/<APP>.db /var/lib/<APP>-app/<APP>.db
cp -f /tmp/migracao-<APP>/uploads/* /var/lib/<APP>-app/uploads/ 2>/dev/null || true
chown -R <APP_USER>:<APP_USER> /var/lib/<APP>-app/uploads
chmod 0750 /var/lib/<APP>-app /var/lib/<APP>-app/uploads
chmod 0640 /var/lib/<APP>-app/uploads/* 2>/dev/null || true

rm -rf /tmp/migracao-<APP>

systemctl start <APP>.service
systemctl status <APP>.service --no-pager
curl -I http://127.0.0.1:<PORTA>/
```

---

## 6. Checklist Rápido e Erros Comuns

### Checklist antes do 1º push
- [ ] Porta `<PORTA>` livre e vinculada apenas a `127.0.0.1`
- [ ] `.gitignore` bloqueia `.db`, uploads, `/config/` e `.env`
- [ ] `./mvnw -B clean verify` verde localmente e nome `<JAR_NAME>` batendo em `pom.xml`, `systemd`, script e workflow
- [ ] `/etc/<APP>.env` criado (`root:<APP_USER>`, `0640`) com senhas fortes
- [ ] Chave pública adicionada com `>>` em `/home/deploy/.ssh/authorized_keys`
- [ ] `/usr/local/sbin/deploy-<APP>.sh` (`0750`) e `/etc/sudoers.d/deploy-<APP>` (`0440`) validado com `visudo -cf`
- [ ] 5 secrets cadastrados no GitHub Actions
- [ ] Nginx com `client_max_body_size 32m` e headers `X-Forwarded-*`

### Troubleshooting rápido
| Sintoma | Causa provável e correção |
| --- | --- |
| `Load key ... error in libcrypto` / `Permission denied` no Actions | `VPS_SSH_KEY` truncada, com formato errado ou chave `.pub` colada no lugar da privada. Cole o arquivo privado completo (`BEGIN` até `END`). |
| `Host key verification failed` | `VPS_HOST` não bate com o host usado em `ssh-keyscan -p <PORTA> -H <VPS_HOST>`. Regere `VPS_SSH_KNOWN_HOSTS`. |
| `502 Bad Gateway` no Nginx com app rodando | Porta divergente entre `systemd` e Nginx, ou SELinux bloqueando (`setsebool -P httpd_can_network_connect 1`). |
| `413 Request Entity Too Large` no upload | Falta `client_max_body_size 32m;` no bloco `server` do Nginx. |
| App sobe mas redireciona/cookie falha em HTTPS | Falta `APP_FORWARD_HEADERS_STRATEGY=web-server` no `.env` ou headers `X-Forwarded-Proto`/`X-Forwarded-Host` no Nginx. |
| Deploy falha no health check e faz rollback | Rode `journalctl -u <APP>.service -n 50 --no-pager` na VPS para ver a exceção exata. |
