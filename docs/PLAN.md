# Plano do projeto — Call Blocker Pessoal (Android)

> App pessoal de bloqueio de chamadas recebidas. Não é distribuído em loja.

## O que faz

- Assume **apenas** o papel de triagem de chamadas do Android (`ROLE_CALL_SCREENING`).
- Abre o discador que o usuário já usa (botão "Abrir telefone"), sem substituí-lo.
- Aplica uma **lista de filtros** locais às chamadas **recebidas**.
- Cada filtro tem: tipo (DDD, prefixo, internacional ou personalizado), padrão, ação
  (bloquear/permitir), estado individual (ligado/desligado), descrição livre e origem.
- Todo padrão é guardado no formato canônico **E.164 sem `+`**: `55` + número nacional.
  `*` funciona como curinga de dígitos: `553198333*` bloqueia todo número que começa
  com esses dígitos depois do código do país.
- **Permitir vence bloquear.** Sem correspondência, a chamada passa. A tela Início repete a
  regra abaixo de "Filtros" e, com um filtro "Fora da agenda" de bloqueio, complementa que ele
  bloqueia toda chamada que não é de contato.
- Chave única de **pausa** da proteção, sem confirmação e sem prazo para reativar.
- Exporta e importa **por partes** (tudo, só configuração ou só registro) em JSON, e importa
  listas simples (`.txt`, um padrão por linha).
- Fontes externas opcionais: só baixa a lista que o usuário ativar; a decisão continua local.
- Três telas no menu lateral: **Início**, **Bloqueios** e **Configurações**.
- **Bloqueios** guarda os últimos 50 com número formatado, filtro que decidiu e horário, e
  permite **liberar o número** ali mesmo (filtro ALLOW exato, com "Desfazer").
- A lista de filtros pode ser filtrada por **Todos / Bloquear / Permitir** (estado só de UI).
- **Notificação** de chamada bloqueada, com chave própria em Configurações (padrão ligada).
- **Configurações**: cor de destaque — cor do sistema (Material You) com precedência, ou
  um dos 11 accents do app (padrão Cinza) — e "Sobre".

## O que **não** faz

- Não substitui o discador e não faz chamadas (`ACTION_CALL` nunca é usado).
- **Nunca bloqueia chamadas feitas pelo usuário**: só avalia `DIRECTION_INCOMING`.
- Não acessa contatos, SMS, histórico de chamadas, localização, microfone ou câmera.
- Não envia números recebidos, contatos ou histórico para servidor algum.
- Não consulta API durante a chamada: a decisão é local (limite de 5 s do Android).
- Não filtra chamadas com identificador oculto/restrito — o Android não as entrega à triagem.
- Não cria conta, não tem anúncios, telemetria ou analytics.
- Não pede permissão de contatos, telefonia, SMS, histórico ou internet; só
  `POST_NOTIFICATIONS` (Android 13+) para avisar sobre bloqueios, e é possível desligar o aviso.

## Permissões

| Permissão | Onde | Por quê |
| --- | --- | --- |
| `android.permission.POST_NOTIFICATIONS` | app (usuário, Android 13+) | notificar chamadas bloqueadas |
| `android.permission.BIND_SCREENING_SERVICE` | `<service>` | o Android só entrega chamadas a um serviço com esse vínculo |

## Como faz

1. `IncomingCallScreeningService` (serviço `CallScreeningService`, com o papel
   `ROLE_CALL_SCREENING`) recebe a chamada. Só `DIRECTION_INCOMING` é avaliada; chamada
   feita pelo usuário responde permitida sem passar pelos filtros.
2. O número vem do handle (`schemeSpecificPart`/`lastPathSegment`, com `tel:` aceito),
   é normalizado para `e164Digits` (`55` + número nacional) e a decisão usa o snapshot
   do DataStore, fora da main thread e com `withTimeout(2 s)`.
3. O telefone é **brasileiro por padrão**: só é estrangeiro quando chega com indicativo
   explícito de outro país (`+` que não seja `+55`, ou `00` que não seja `0055`). Assim
   `0303…`, `0800…`, `0900…`, `0300…`, `0500…` e números empresariais de 8 dígitos
   (`4003…`, `4004…`) nunca caem no filtro Internacional.
4. Decisão: proteção pausada → permitir; número sem dígitos → permitir; regra **permitir**
   que casa → permitir; regra **bloquear** que casa → bloquear; nada casou → permitir.
   Regras de padrão só valem para números brasileiros; a regra Internacional casa o resto;
   "Fora da agenda" casa qualquer número com dígitos, brasileiro ou estrangeiro (número sem
   dígitos continua permitido).
5. **Fail-open**: exceção, timeout ou estado indisponível responde permitindo; a resposta é
   única, sai da corrotina de decisão e um watchdog de 4 s garante o limite de 5 s.
6. Bloqueio usa `setDisallowCall(true)` + `setRejectCall(true)`, mantendo o log de chamadas
   e a notificação do sistema. Cada bloqueio entra num log local com os últimos 50
   (número, padrão, descrição/tipo do filtro e horário), visível na tela **Bloqueios**.
7. Com a chave de notificação ligada, o serviço publica um aviso no canal "Bloqueios" com o número
   e o filtro; a publicação acontece fora do caminho crítico da resposta ao Telecom e respeita a
   permissão de notificações do sistema.
8. Contatos não chegam ao serviço (o próprio Android os exclui), então não é preciso permissão de contatos.
9. Filtros ficam persistidos no aparelho (DataStore) e são criados/editados na tela **Início**
   (FAB + modal). O modal de criação tem modelos de um toque ("Telemarketing (prefixo 0303)",
   "Chamadas internacionais" e "Fora da agenda" — este último não vem instalado) para recriar
   filtros apagados por engano; o que já existe não aparece. Chips "Todos / Bloquear / Permitir"
   filtram a lista sem alterar os dados; em "Todos" as regras Permitir aparecem antes das
   Bloquear, preservando a ordem de criação dentro de cada grupo (só apresentação). Cada linha
   recebe um fundo leve pela ação (errorContainer a 15% para Bloquear; par de sucesso verde do
   tema, também a 15%, para Permitir), fixo no claro/escuro e fora do accent.
10. Na tela **Bloqueios**, "Permitir este número" cria um filtro ALLOW com padrão exato
    (`5531983334444`, sem `*`), `kind = PATTERN` e descrição "Permitido pelo registro"; o
    snackbar "Número liberado" tem **Desfazer**, que remove exatamente essa regra. Se o número
    já tem ALLOW exato, a ação fica desabilitada ("já permitido").
11. A tela **Início** mostra o estado do papel de triagem ("Triagem liberada",
    "O Android precisa liberar…" ou "papel indisponível"), com "Ativar bloqueio" quando falta e
    sem botão inerte quando o aparelho não oferece a triagem; a chave de proteção continua sendo
    o controle independente do usuário.
12. **Configurações** guarda as chaves de notificação, de cor do sistema (ligada por padrão) e
    do accent escolhido (padrão Cinza), e mostra "Sobre" com versão e "Nenhum dado sai do
    aparelho". A cor do sistema usa Material You no Android 12+ e tem precedência quando ligada;
    desligada, vale o accent escolhido entre Azul, Teal, Verde, Amarelo, Laranja, Vermelho, Rosa,
    Roxo, Índigo, Marrom e Cinza. As superfícies neutras não mudam com a escolha.
13. Importação/exportação usam o seletor de documentos do Android (sem permissão de
    armazenamento). O envelope v2 traz `version`, `kind` (`ALL`/`SETTINGS`/`LOG`) e só as
    seções que o arquivo contém (`settings` e/ou `blockLog`); as seções precisam bater
    exatamente com o `kind` e `SETTINGS`/`ALL` exigem a chave `filters` (lista vazia limpa,
    omissão é inválida). A importação confirma antes e aplica apenas o que veio; o registro é
    ordenado por `blockedAt` e cortado nos 50 mais recentes. O v1 (filtros na raiz) continua
    entrando como configuração sem preferências; versões acima de 2 e arquivos inválidos mantêm
    os dados atuais. "Abrir telefone" usa `ACTION_DIAL`, sem `ACTION_CALL`.
14. Nenhum caminho da chamada acessa rede; o manifest declara só `POST_NOTIFICATIONS` (usuário)
    e o serviço com `BIND_SCREENING_SERVICE`.

## Modelo de um filtro

```json
{
  "id": "8f1c...",
  "pattern": "553198333*",
  "action": "BLOCK",
  "kind": "PATTERN",
  "description": "Celular do trabalho",
  "enabled": true,
  "sourceId": null
}
```

- `pattern`: sempre canônico, `55` + número nacional + dígitos/`*`; `*` casa com zero ou
  mais dígitos e o padrão é ancorado no número inteiro. DDD vira `5511*`, prefixo vira
  `550303*` e o personalizado `3198333*` vira `553198333*`.
- A origem define a forma do padrão. Entrada da UI (criar/editar) e importação de
  texto são **nacionais** e sempre recebem `55`: `5591234*` (DDD 55) vira
  `555591234*` e `3198333*` vira `553198333*`. JSON e armazenamento já são
  **canônicos** e não são prefixados de novo: `5555123*` permanece.
- Editar preenche o campo com a parte nacional (remove exatamente um `55` inicial) e
  salvar recompõe o canônico, sem duplicar.
- Filtros gravados por versões anteriores são migrados na leitura do armazenamento (e na
  importação de JSON), preservando id, kind, ação e descrição: `0303*` vira
  `550303*` e `11*` vira `5511*`.
- `kind`: `PATTERN`, `DDD`, `PREFIX`, `INTERNATIONAL` ou `NOT_IN_CONTACTS`
  (internacional e fora da agenda não têm padrão, `pattern: ""`).
  JSON antigo sem `kind` é lido como `PATTERN`.
- `action`: `BLOCK` ou `ALLOW`.
- `description`: rótulo livre opcional (até 80 caracteres); não participa da decisão nem da
  deduplicação.
- `enabled`: desligar mantém o filtro salvo, sem reativação automática.
- `sourceId`: `null` para filtro manual; id da fonte quando veio de lista externa.

## Filtros pré-definidos

O app nasce com dois filtros, ambos ligados:

```text
550303*  →  bloquear prefixo 0303 (telemarketing, Anatel)
Internacional → bloquear qualquer chamada de fora do Brasil
```

Se o usuário apagar tudo, eles não voltam.

## Limitações do 0303

- O 0303 é um Código Não Geográfico de 11 dígitos (`0303` + 7), sem DDD. O zero inicial é
  preservado: `03031234567` vira `5503031234567`.
- Se a operadora entregar o 0303 **sem** o zero inicial, o filtro `550303*` não casa; nesse
  caso crie um filtro personalizado `55303*`.
- Um número estrangeiro entregue **sem** `+` seria tratado como brasileiro (caso raro). A
  escolha é proposital: prevalece não bloquear número brasileiro por engano.
- O zero de tronco só é removido quando o resto tem 10–11 dígitos e começa com um DDD
  brasileiro válido; por isso `031983334444` vira `5531983334444`, mas `03031234567`
  permanece `5503031234567`.
- O zero de tronco antes do código do país também é removido: `055 31 98333-4444` vira
  `5531983334444`, igual a `0055 31 98333-4444` e a `+55 31 98333-4444`.

## Etapas

1. Esqueleto do projeto + motor de regras + testes.
2. Tela única (pausa, lista com toggles, adicionar/remover, importar/exportar) + persistência.
3. Serviço de triagem, papel do Android, filtro pré-definido e documentação final.
