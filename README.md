# Bloqueio Pessoal — filtro de chamadas para Android

![Gerado com IA](https://img.shields.io/badge/gerado%20com-IA-7C4DFF)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF)
![Android](https://img.shields.io/badge/Android-10%2B-3DDC84)
![Material 3](https://img.shields.io/badge/Material%203-Compose-6750A4)
![Testes](https://img.shields.io/badge/testes-287%20JVM-4CAF50)

App **pessoal** de bloqueio de chamadas recebidas no Android. Sem conta, sem anúncios, sem
telemetria e sem rede. Não substitui o discador: usa a função de triagem de chamadas do próprio
Android e abre o seu app de telefone quando você quer ligar.

> Este projeto não é distribuído em loja. Foi construído para uso próprio, com o Android liberando
> a função de "Identificador de chamadas e spam" para ele.

## Como foi gerado

Projeto escrito por agentes de IA no **OpenCode**, com revisão a cada etapa.

| Papel | Modelo |
|---|---|
| Planejamento e decisões de produto | **GPT-6 Luna** |
| Implementação (subagentes) e revisão de código/visual | **DeepSeek V4.1 Flash 1017** (`opencode-go`) |
| Revisão automática de código (`open-code-review` / OCR) | **hy4-flash** |

- Registro conferido nas sessões do OpenCode (`model.id` de cada mensagem): o agente `plan`
  rodou `gpt-6-luna`; `build` e os subagentes `general` rodaram `deepseek-v4.1-flash`; o
  `open-code-review` rodou `hy4-flash`. Os subagentes herdam o modelo da sessão, sem troca manual
  por tarefa.
- **Processo:** cada etapa passava por um revisor de código (Android moderno, correção, gambiarra) e
  um revisor visual (só screenshots, com nota); só avançava sem achados bloqueantes e com o visual
  aprovado. Os achados voltavam ao implementador até zerar.
- **Verificação automática:** OCR nos commits, testes unitários, `lint` e build.
- **Testes no aparelho:** Samsung Galaxy M31 (SM-M315F, Android 13) e um Redmi M2101K7BI via ADB;
  telas conferidas e estado persistido verificado no DataStore.

## Tecnologia

| Item | Versão / escolha |
|---|---|
| Linguagem | Kotlin 2.4.21 |
| UI | Jetpack Compose + Material Design 3 (Material You: cor dinâmica do sistema) |
| Build | Gradle 8.14.3 + AGP 8.13.2 |
| SDK | `compileSdk`/`targetSdk` 36, `minSdk` 29 (Android 10+) |
| Persistência | DataStore Preferences + `kotlinx.serialization` |
| Chamadas | `CallScreeningService` (`ROLE_CALL_SCREENING`) |
| Testes | JUnit 4 — 341 testes JVM |

APK release (R8 + recursos encolhidos): ~3 MB; debug: ~31 MB. Permissões:

| Permissão | Onde | Para quê |
|---|---|---|
| `POST_NOTIFICATIONS` | app (usuário, Android 13+) | mostrar a notificação de chamada bloqueada |
| `BIND_SCREENING_SERVICE` | serviço | permitir que o Android entregue as chamadas à triagem |

Nada de contatos, SMS, histórico, telefonia ou internet.

## O que faz

- Bloqueia **chamadas recebidas** por filtros locais.
- Filtros por **DDD inteiro**, **prefixo inicial** ("começa com"), **chamadas internacionais**,
  **fora da agenda** (toda chamada que chega ao serviço) e **personalizado** com `*`.
- Cada filtro tem ação (Bloquear/Permitir), estado individual (liga/desliga) e uma descrição livre.
- **Permitir vence Bloquear**: uma exceção (ex.: DDD 31) libera o número mesmo com outro filtro
  bloqueando.
- Cada linha de filtro tem um **fundo leve** pela ação (vermelho do erro para Bloquear e verde do
  app para Permitir, a 15%), igual no claro e no escuro e independente do accent.
- Chave única de **pausa** da proteção, com efeito imediato e sem confirmação.
- **Exporta e importa por partes**: tudo (configuração + registro), só a configuração de
  bloqueio ou só o registro de chamadas, em JSON; listas `.txt` também podem ser importadas.
- Modelos de um toque para recriar os filtros padrão apagados por engano e para criar o
  filtro **Fora da agenda** (que não vem instalado).
- **Três telas** no menu lateral: Início, Bloqueios e Configurações.
- **Bloqueios** mostra os últimos 50 com o número formatado, o filtro que decidiu (descrição ou
  padrão) e o horário; dá para limpar com confirmação.
- **Sobre** com a versão atual, o repositório e o download do APK — links abertos no navegador
  do sistema, sem o app acessar a rede.
- **Notificação** de chamada bloqueada (canal próprio), que pode ser desligada em Configurações;
  um botão **"Enviar notificação de teste"** confere o canal com número e filtro fictícios.
- **Configurações**: ligar/desligar a notificação e escolher a **cor de destaque** — a cor do
  sistema (Material You, com precedência quando ligada) ou uma das 11 cores do app (Azul,
  Teal, Verde, Amarelo, Laranja, Vermelho, Rosa, Roxo, Índigo, Marrom e Cinza, o padrão), em
  uma paleta recolhível. O fundo neutro não muda ao alternar; "Sobre" mostra a versão e
  "Nenhum dado sai do aparelho".

## O que **não** faz

- Não substitui o app de telefone e **nunca** bloqueia chamadas que você faz (só avalia
  `DIRECTION_INCOMING`).
- Não acessa contatos: o Android não entrega à triagem as chamadas de quem está na sua agenda.
- Não acessa SMS, histórico de chamadas, localização, microfone ou câmera.
- Não pede permissão de telefonia: "Abrir telefone" só usa `ACTION_DIAL`.
- Não usa internet: não há permissão de rede e nada é enviado para servidor.
- Não consulta API durante a chamada — a decisão é local.
- Não filtra chamadas com identificador oculto/restrito: o Android não as entrega ao serviço.

## Telas

As imagens são geradas na JVM pelo `ScreenshotTest` (Roborazzi + Robolectric), sem aparelho, e
ficam em `docs/screenshots/`. Para regerar: `./gradlew testDebugUnitTest --tests '*ScreenshotTest'`.

| Início | Novo filtro | Editar filtro |
|:---:|:---:|:---:|
| ![Início com filtros Permitir e Bloquear, proteção ativa](docs/screenshots/01-inicio.png) | ![Modal Novo filtro com a seção Modelos](docs/screenshots/02-novo-filtro.png) | ![Modal Editar filtro com o tipo somente leitura](docs/screenshots/03-editar-filtro.png) |

| Bloqueios | Configurações |
|:---:|:---:|
| ![Total bloqueado e registros dos últimos 7 dias](docs/screenshots/04-bloqueios.png) | ![Notificações, aparência, dados e sobre](docs/screenshots/05-configuracoes.png) |

No fim das Configurações, o **Sobre** mostra a versão instalada (abre a página daquela release), o
[repositório no GitHub](https://github.com/skay1994/custom-spam-callblocker-android) e o
[download do APK](https://github.com/skay1994/custom-spam-callblocker-android/releases/latest). Os
três apenas entregam a URL ao navegador do sistema — o app não tem permissão de internet:

| Sobre | Sobre no modo escuro |
|:---:|:---:|
| ![Versão, repositório e download do APK no Sobre](docs/screenshots/05-configuracoes-sobre.png) | ![Sobre no modo escuro](docs/screenshots/05-configuracoes-sobre-escuro.png) |

No registro que já está coberto por um ALLOW, a linha mostra o chip "Permitido" e o menu oferece
"Bloquear número" (remove o ALLOW, com Desfazer), além de "Ligar" e "Remover" (em vermelho):

![Menu de um registro de bloqueio](docs/screenshots/04-bloqueios-menu.png)

Quando só restam registros com mais de 7 dias, o total continua no topo, a lista fica vazia e a
lixeira continua disponível:

![Bloqueios com total antigo](docs/screenshots/04-bloqueios-antigos.png)

### Modo escuro

O app segue o tema claro/escuro do sistema — as superfícies neutras acompanham e a cor de destaque
escolhida continua valendo (azul nas capturas abaixo).

| Início | Novo filtro | Editar filtro |
|:---:|:---:|:---:|
| ![Início no modo escuro](docs/screenshots/01-inicio-escuro.png) | ![Novo filtro no modo escuro](docs/screenshots/02-novo-filtro-escuro.png) | ![Editar filtro no modo escuro](docs/screenshots/03-editar-filtro-escuro.png) |

| Bloqueios | Configurações |
|:---:|:---:|
| ![Bloqueios no modo escuro](docs/screenshots/04-bloqueios-escuro.png) | ![Configurações no modo escuro, com a cor de destaque azul](docs/screenshots/05-configuracoes-escuro.png) |

O menu de um registro também acompanha o tema escuro:

![Menu de um registro no modo escuro](docs/screenshots/04-bloqueios-menu-escuro.png)

O menu lateral (hambúrguer na barra superior) alterna entre:

- **Início**: estado do papel de triagem, chave de proteção, lista de filtros e o botão **+** para
  criar. Abaixo de "Filtros", uma linha lembra que Permitir vence Bloquear; no chip **Todos** as
  regras Permitir aparecem antes das Bloquear, sem mudar a decisão.
- **Bloqueios**: mostra o **total de bloqueios registrados neste aparelho** no topo e a lista dos
  últimos **7 dias**, com o filtro que decidiu e o horário; o armazenamento guarda até 50 para
  exportação/contagem. O total começa a contar nesta versão: na migração ele usa o número de
  registros guardados (até 50), não o histórico anterior completo. A lixeira no topo remove todos
  (histórico e total) com confirmação e o menu de cada registro permite liberar ou bloquear o
  número de novo (com Desfazer), abrir o discador ou remover aquele registro (com Desfazer).
- **Configurações**: notificação de bloqueio, cor de destaque, exportar/importar por partes,
  "Abrir telefone" e "Sobre".

## Como um filtro é criado

Na tela principal, o botão flutuante **+** abre o modal "Novo filtro":

1. **Tipo**: DDD inteiro, Começa com, Chamadas de fora do Brasil, Fora da agenda ou
   Personalizado.
2. **Campos do tipo** — para DDD, aceita vários de uma vez (`11, 21`); para "Começa com", os
   dígitos iniciais; para personalizado, o padrão com `*`; "Fora da agenda" e Internacional
   não têm campo.
3. **Ação**: Bloquear ou Permitir.
4. **Descrição** (opcional, 80 caracteres) — aparece como subtítulo na lista.

Para **editar**, toque na linha do filtro: o mesmo modal abre preenchido. O tipo não muda; o
resto (padrão, ação, descrição) muda. Excluir fica dentro do modal de edição, com confirmação.

### Formato de um filtro

Todo filtro é salvo no formato **E.164 sem `+`**: `55` + número nacional + `*`.

```json
{
  "pattern": "553198333*",
  "action": "BLOCK",
  "kind": "PATTERN",
  "enabled": true,
  "description": "Números que começam com 3198333"
}
```

Você digita `3198333*` e o app grava `553198333*`. O `*` vale por qualquer quantidade de
dígitos (inclusive nenhum), então o filtro acima pega de `5531983330000` a `5531983339999`.

Regras do formato:

- DDD `11` → `5511*`
- Começa com `0303` → `550303*`
- Personalizado `3198333*` → `553198333*`
- Internacional → sem padrão (`kind: INTERNATIONAL`)
- Fora da agenda → sem padrão (`kind: NOT_IN_CONTACTS`, `pattern: ""`)

### Exportar e importar

O botão **Exportar** abre uma folha com três opções, cada uma gravando um arquivo próprio pelo
seletor de documentos do Android:

| Opção | Arquivo | Conteúdo |
|---|---|---|
| Tudo | `bloqueio-tudo.json` | configuração de bloqueio + registro |
| Só configuração de bloqueio | `bloqueio-config.json` | filtros, proteção e preferências |
| Só registro de chamadas | `bloqueio-registro.json` | os últimos bloqueios |

O arquivo v2 tem `version`, `kind` (`ALL`, `SETTINGS` ou `LOG`) e só as seções que vieram
(`settings` e/ou `blockLog`); seções ausentes são `null`. A importação pede confirmação e
substitui **apenas** o que o arquivo traz — importar "só configuração" não mexe no registro, e
vice-versa. JSON v1 (filtros na raiz) continua sendo lido como configuração sem preferências;
versões acima de 2, arquivos malformados e arquivos cujas seções não batem com o `kind` (nem
faltando, nem sobrando) são recusados sem alterar nada. `SETTINGS` sem a chave `filters` também é
recusado; `filters: []` explícito limpa os filtros. O registro importado é ordenado por horário e
guarda os 50 bloqueios mais recentes.

## Filtros que já vêm no app

| Filtro | Padrão | Ação |
|---|---|---|
| Telemarketing (prefixo 0303) | `550303*` | Bloquear |
| Chamadas de fora do Brasil | — (internacional) | Bloquear |

Nada além disso é pré-instalado. Apagar tudo **não** recria os padrões automaticamente: use a
seção **Modelos** no modal de criação para recriá-los em um toque.

## Limitações conhecidas

- **0303 sem o zero:** se a operadora entregar o número sem o `0` inicial, `550303*` não casa.
  Crie um filtro personalizado `55303*`.
- **Estrangeiro sem `+`:** um número de fora entregue sem código de país é tratado como
  brasileiro (preferimos não bloquear número nacional por engano). O filtro Internacional pega os
  casos com `+CC`.
- **Números curtos/empresariais** (`4003…`, `4004…`, `0300…`, `0800…`) são tratados como
  brasileiros e nunca caem no filtro Internacional.
- **Papel do sistema:** o bloqueio só acontece com o app escolhido em *Configurações → Apps →
  Apps padrão → Identificador de chamadas e spam*. A tela mostra esse estado e tem o botão para
  ativar.
- **Notificação:** no Android 13+ ela só aparece com a permissão de notificações concedida. Se for
  negada, a chave continua ligada e a tela de Configurações avisa que o sistema bloqueou o aviso.

## Como construir

```bash
export JAVA_HOME=/caminho/para/jdk-21
export ANDROID_HOME=/caminho/para/Android/Sdk
./gradlew assembleRelease      # APK otimizado (R8) em app/build/outputs/apk/release/
./gradlew assembleDebug        # APK debug, sem minificação
./gradlew testDebugUnitTest    # 341 testes
./gradlew lintDebug
```

A release é **sempre assinada**: com as quatro variáveis do keystore usa a chave estável; sem
elas, usa a chave debug **local**. O download em **Releases** é o APK release otimizado. Para
instalar um build local:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

### Versão do app

O Gradle lê `appVersionName` e `appVersionCode` das properties, com defaults para o build
local: **0.1.2** e **102** (`major * 10000 + minor * 100 + patch`). A tela "Sobre" mostra o
`BuildConfig.VERSION_NAME` do build.

No CI, uma tag `vX.Y.Z` define a versão: o workflow extrai o `X.Y.Z` de `GITHUB_REF_NAME`,
calcula `versionCode = X*10000 + Y*100 + Z` e passa os dois via `-P` para o mesmo comando
Gradle que roda build, testes e lint. Push sem tag usa os defaults.

Para bumpar: crie e envie a tag `vX.Y.Z` (o `versionCode` sai da tag) e, se quiser que o build
local também mostre a nova versão, atualize os defaults em `app/build.gradle.kts`. Para testar
sem tag:

```bash
./gradlew assembleDebug -PappVersionName=X.Y.Z -PappVersionCode=$((X * 10000 + Y * 100 + Z))
```

Exemplos: `0.1.2` → 102, `0.2.0` → 200, `1.0.0` → 10000.

### Assinatura estável (CI)

Cada runner do GitHub gera um keystore novo, então APKs de builds diferentes sairiam com
assinaturas diferentes e o Android recusaria a atualização ("signatures do not match"). O workflow
assina o **APK release** com um keystore fixo (`stable`) quando os quatro secrets existem e é esse
APK que vai para o artefato e para a release. Sem os secrets, o build local ainda gera uma release,
mas assinada com a **chave debug local**: ela **não instala por cima** da release do CI
(`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) e, como `allowBackup="false"`, desinstalar apaga filtros e
registro. Para atualizar sem perder dados, use sempre o APK da release do CI (mesma chave). Debug e
release usam a mesma chave e o mesmo `applicationId` (sem sufixo) quando o keystore estável está
configurado.

Gerar o keystore (guarde o `.jks` e as senhas fora do repositório):

```bash
keytool -genkeypair -v -keystore bloqueio-pessoal.jks \
  -alias bloqueio-pessoal -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass 'SENHA_FORTE' -keypass 'SENHA_FORTE'
base64 -w0 bloqueio-pessoal.jks > keystore.b64   # no macOS: base64 -i
```

Subir os quatro secrets no repositório:

```bash
gh secret set ANDROID_KEYSTORE_BASE64 < keystore.b64
gh secret set ANDROID_KEYSTORE_PASSWORD --body 'SENHA_FORTE'
gh secret set ANDROID_KEY_ALIAS --body 'bloqueio-pessoal'
gh secret set ANDROID_KEY_PASSWORD --body 'SENHA_FORTE'
```

O workflow decodifica o keystore em `$RUNNER_TEMP/keystore.jks` e exporta `KEYSTORE_PATH`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD`; o Gradle usa esses valores para criar a
configuração `stable` e aplicá-la em **debug e release**. `*.jks` e `*.keystore` já estão no
`.gitignore`; nunca versione o keystore, o `.b64` nem as senhas.

## Estrutura

```text
app/src/main/java/dev/skay1994/callblocker/
  domain/      regras, normalização de número, decisão, padrões com curinga
  data/        DataStore, codecs JSON, importação/exportação, filtros padrão
  screening/   serviço de triagem, notificação e verificação do papel do Android
  ui/          telas Compose (Início/Bloqueios/Configurações), ViewModel e tema Material 3
docs/PLAN.md   plano do produto: o que faz, o que não faz, como faz
```

## Privacidade

- Sem permissão de internet; nenhum número sai do aparelho.
- `allowBackup="false"`: filtros e histórico não entram no backup do sistema.
- Nenhum contato, SMS ou histórico de chamadas é lido.
- O registro de bloqueios guarda apenas número, padrão que decidiu, descrição/tipo do filtro e
  horário, localmente.

## Licença

Uso pessoal. Sem licença de distribuição definida.
