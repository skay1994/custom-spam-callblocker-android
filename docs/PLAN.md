# Plano do projeto — Call Blocker Pessoal (Android)

> App pessoal de bloqueio de chamadas recebidas. Não é distribuído em loja.

## O que faz

- Assume **apenas** o papel de triagem de chamadas do Android (`ROLE_CALL_SCREENING`).
- Abre o discador que o usuário já usa (botão "Abrir telefone"), sem substituí-lo.
- Aplica uma **lista de filtros** locais às chamadas **recebidas**.
- Cada filtro tem: padrão, ação (bloquear/permitir), estado individual (ligado/desligado) e origem.
- Padrões usam `*` como curinga de dígitos: `3198333*` bloqueia todo número que começa com esses dígitos.
- **Permitir vence bloquear.** Sem correspondência, a chamada passa.
- Chave única de **pausa** da proteção, sem confirmação e sem prazo para reativar.
- Importa e exporta filtros (JSON) e importa listas simples (`.txt`, um padrão por linha).
- Fontes externas opcionais: só baixa a lista que o usuário ativar; a decisão continua local.

## O que **não** faz

- Não substitui o discador e não faz chamadas (`ACTION_CALL` nunca é usado).
- **Nunca bloqueia chamadas feitas pelo usuário**: só avalia `DIRECTION_INCOMING`.
- Não acessa contatos, SMS, histórico de chamadas, localização, microfone ou câmera.
- Não envia números recebidos, contatos ou histórico para servidor algum.
- Não consulta API durante a chamada: a decisão é local (limite de 5 s do Android).
- Não filtra chamadas com identificador oculto/restrito — o Android não as entrega à triagem.
- Não cria conta, não tem anúncios, telemetria ou analytics.

## Como faz

1. `IncomingCallScreeningService` recebe a chamada, normaliza o número para o formato nacional
   (remove `+55` e zeros à esquerda) e decide com as regras já carregadas em memória.
2. Decisão: proteção pausada → permitir; regra **permitir** que casa → permitir;
   regra **bloquear** que casa → bloquear; nada casou → permitir.
3. Contatos não chegam ao serviço (o próprio Android os exclui), então não é preciso permissão de contatos.
4. Filtros ficam persistidos no aparelho (DataStore) e são editados na tela única do app.
5. Importação/exportação usam o seletor de documentos do Android (sem permissão de armazenamento).

## Modelo de um filtro

```json
{
  "id": "8f1c...",
  "pattern": "3198333*",
  "action": "BLOCK",
  "enabled": true,
  "sourceId": null
}
```

- `pattern`: dígitos e `*`; `*` casa com zero ou mais dígitos. O padrão é ancorado no número inteiro.
- `action`: `BLOCK` ou `ALLOW`.
- `enabled`: desligar mantém o filtro salvo, sem reativação automática.
- `sourceId`: `null` para filtro manual; id da fonte quando veio de lista externa.

## Filtro pré-definido de exemplo

O app nasce com um filtro de exemplo (ligado) que demonstra o formato:

```text
0303*  →  bloquear prefixo 0303 (telemarketing, Anatel)
```

## Etapas

1. Esqueleto do projeto + motor de regras + testes.
2. Tela única (pausa, lista com toggles, adicionar/remover, importar/exportar) + persistência.
3. Serviço de triagem, papel do Android, filtro pré-definido e documentação final.
