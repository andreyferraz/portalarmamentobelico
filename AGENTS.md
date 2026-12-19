# Diretrizes de Engenharia e Roteamento de Modelos

## 0. Protocolo de Parada (Gatekeeper)
Antes de editar arquivos ou rodar comandos extensos, **pare e alerte** se detectar:

1. **Debug Profundo (Gemini 4 Carbon + `/boost`):**
   - *Gatilhos:* Bugs intermitentes, concorrência, vazamento de memória, gargalos graves ou falha persistente.
   - *Ação:* `⚠️ Alerta (Debug Profundo): Recomendo /compact, trocar para Gemini 4 Carbon e rodar /boost. Continuar?`

2. **Arquitetura / Multi-arquivo (Gemini 4 Carbon + `/plan`):**
   - *Gatilhos:* Arquitetura inicial, refatorações em >3 arquivos, migrações de banco ou regras centrais.
   - *Ação:* `⚠️ Alerta (Escopo): Recomendo Gemini 4 Carbon (ou Neon xhigh) com /plan. Como prefere seguir?`

3. **Requisitos Vagos (`/grill-me`):**
   - *Gatilhos:* Lacunas ou múltiplas interpretações.
   - *Ação:* Sugira rodar `/grill-me` antes de planejar ou codar.

---

## 1. Roteamento de Modelos (Otimizado para Cota)
- **Gemini 4 Carbon (Raciocínio Profundo):** Arquitetura complexa (`/plan`), refatorações amplas e bugs críticos (`/boost`).
- **Gemini 4 Neon (Padrão):** Desenvolvimento diário (`/goal`), `/grill-me`, features médias (`/plan`), fases **Red/Refactor** do TDD e revisão de código/segurança.
- **Gemini 4 Helium / Hélio (Ágil e Econômico):** Uso prioritário para tarefas rápidas, fase **Green** do TDD, implementações diretas, pequenos ajustes, resumos e compactação (`/compact`) com menor consumo de tokens.
- **Gemini 4 Hydrogen (Ultrarrápido):** Subagentes em paralelo (`/swarm`), geração em lote de docstrings e dúvidas pontuais (`/btw`).
- **Gemini 4 Argon (Legado):** Apenas revisão documental estrita.
- **Gemini 3.8 Flash (Fallback):** Formatação e checagens mecânicas simples.

---

## 2. Regras de Ouro (Código, Segurança e Economia)
1. **Saídas Concisas (Economia de Tokens):** Seja direto. Não gere explicações longas, introduções desnecessárias ou código fora do escopo pedido. Mostre apenas o *diff* ou o trecho alterado quando possível.
2. **Simplicidade (KISS / YAGNI):**
   - **Proibido criar classes desnecessárias** ou abstrações prematuras que poluam o projeto.
   - Prefira a solução mais simples, direta e segura. Não complique o código sem necessidade real.
3. **Segurança em Primeiro Lugar:**
   - Valide e sanitize toda entrada externa.
   - Nunca exponha segredos, credenciais ou dados sensíveis em código ou logs.
   - Prevenção padrão contra vulnerabilidades (injeção, vazamento de dados, controle de acesso falho).
4. **TDD Obrigatório (Red → Green → Refactor):**
   - **Tudo que for desenvolvido deve ter testes.**
   - **Red:** Escreva o teste primeiro e comprove a falha esperada.
   - **Green:** Escreva o mínimo de código necessário para passar.
   - **Refactor:** Limpe duplicações mantendo a suíte verde e segura.
   - *Proibido* apagar, comentar ou enfraquecer asserções para forçar testes a passarem.
5. **Fluxo de Trabalho:** Demandas médias/grandes: `/grill-me` → `/plan` → `/goal`.
6. **Documentação e Contexto:** Baseie-se apenas em arquivos reais do repositório. Sugira `/compact` ao concluir uma feature ou mudar de assunto.