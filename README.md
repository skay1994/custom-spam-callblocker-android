# Bloqueio Pessoal — filtro de chamadas para Android

App **pessoal** de bloqueio de chamadas recebidas no Android. Sem conta, sem anúncios, sem
telemetria e sem rede. Não substitui o discador: usa a função de triagem de chamadas do próprio
Android e abre o seu app de telefone quando você quer ligar.

> Este projeto não é distribuído em loja. Foi construído para uso próprio, com o Android liberando
> a função de "Identificador de chamadas e spam" para ele.

## Como foi gerado

- **Modelo principal:** DeepSeek V4.1 Flash 1017 (provider `opencode-go`), rodando no OpenCode.
- **Processo:** desenvolvimento em etapas com subagentes — um implementa, um revisor de código
  (Android moderno, correção, gambiarra) e um revisor visual (só screenshots, com nota). Cada etapa
  só avançava com o revisor de código sem achados bloqueantes e o visual aprovado.
- **Verificação automática:** `open-code-review` (OCR) nos commits, além de testes unitários,
  lint e build.
- **Testes no aparelho:** Samsung Galaxy M31 (SM-M315F, Android 13) via ADB; telas conferidas e
  estado persistido verificado no DataStore.

## Tecnologia

| Item | Versão / escolha |
|---|---|
| Linguagem | Kotlin 2.4.21 |
| UI | Jetpack Compose + Material Design 3 (Material You: cor dinâmica do sistema) |
| Build | Gradle 8.14.3 + AGP 8.13.2 |
| SDK | `compileSdk`/`targetSdk` 36, `minSdk` 29 (Android 10+) |
| Persistência | DataStore Preferences + `kotlinx.serialization` |
| Chamadas | `CallScreeningService` (`ROLE_CALL_SCREENING`) |
| Testes | JUnit 4 — 164 testes JVM |

APK debug: ~31 MB. Manifest **sem permissões de usuário** (só a permissão do próprio serviço de
triagem, exigida pelo Android).

## O que faz

- Bloqueia **chamadas recebidas** por filtros locais.
- Filtros por **DDD inteiro**, **prefixo inicial** ("começa com"), **chamadas internacionais** e
  **personalizado** com `*`.
- Cada filtro tem ação (Bloquear/Permitir), estado individual (liga/desliga) e uma descrição livre.
- **Permitir vence Bloquear**: uma exceção (ex.: DDD 31) libera o número mesmo com outro filtro
  bloqueando.
- Chave única de **pausa** da proteção, com efeito imediato e sem confirmação.
- Importa/exporta filtros em JSON e importa listas `.txt` (um padrão por linha).
- Modelos de um toque para recriar os filtros padrão apagados por engano.
- Registro local dos últimos bloqueios.

## O que **não** faz

- Não substitui o app de telefone e **nunca** bloqueia chamadas que você faz (só avalia
  `DIRECTION_INCOMING`).
- Não acessa contatos: o Android não entrega à triagem as chamadas de quem está na sua agenda.
- Não acessa SMS, histórico de chamadas, localização, microfone ou câmera.
- Não usa internet: não há permissão de rede e nada é enviado para servidor.
- Não consulta API durante a chamada — a decisão é local.
- Não filtra chamadas com identificador oculto/restrito: o Android não as entrega ao serviço.

## Como um filtro é criado

Na tela principal, o botão flutuante **+** abre o modal "Novo filtro":

1. **Tipo**: DDD inteiro, Começa com, Chamadas de fora do Brasil ou Personalizado.
2. **Campos do tipo** — para DDD, aceita vários de uma vez (`11, 21`); para "Começa com", os
   dígitos iniciais; para personalizado, o padrão com `*`.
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

## Como construir

```bash
export JAVA_HOME=/caminho/para/jdk-21
export ANDROID_HOME=/caminho/para/Android/Sdk
./gradlew assembleDebug        # APK em app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # 164 testes
./gradlew lintDebug
```

Instalar no aparelho:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Estrutura

```text
app/src/main/java/dev/skay1994/callblocker/
  domain/      regras, normalização de número, decisão, padrões com curinga
  data/        DataStore, codecs JSON, importação/exportação, filtros padrão
  screening/   serviço de triagem e verificação do papel do Android
  ui/          tela única Compose, ViewModel e tema Material 3
docs/PLAN.md   plano do produto: o que faz, o que não faz, como faz
```

## Privacidade

- Sem permissão de internet; nenhum número sai do aparelho.
- `allowBackup="false"`: filtros e histórico não entram no backup do sistema.
- Nenhum contato, SMS ou histórico de chamadas é lido.
- O registro de bloqueios guarda apenas número, padrão que decidiu e horário, localmente.

## Licença

Uso pessoal. Sem licença de distribuição definida.
