# Quickstart: Doses Pendentes até Confirmação ou Pulo

**Feature**: `008-pending-until-resolved` | **Date**: 2026-09-02

Validação manual + API após implementar plan/tasks. Contratos:
[contracts/openapi.yaml](./contracts/openapi.yaml),
[contracts/ui-doses.md](./contracts/ui-doses.md). Modelo:
[data-model.md](./data-model.md).

## Prerequisites

- Stack no ar (`docker compose` em `deploy/` ou Quarkus + `ng serve` + Postgres)
- Usuário na whitelist com login Google
- Medicamento com agenda **ativa** (dias de hoje + pelo menos um horário)

## Setup

```bash
docker compose -f deploy/docker-compose.yml up -d --build
```

## US1 — Permanecer na lista depois do horário e da virada do dia

1. Ter uma dose pendente no horário (criar agenda com horário = agora, ou
   esperar o scheduler).
2. Abrir `/doses`: o item aparece com data e hora.
3. Não tomar nem pular. Esperar **mais de 2 horas** (ou, em teste, dose com
   `scheduledAt` no passado).
4. **Esperado**: ainda `PENDING` em `/doses`; **não** em Histórico como pulada.
5. Se a data virar, **Esperado**: o mesmo item continua em `/doses` com a
   data original.

### API

```http
GET /api/doses?status=PENDING
→ 200; item presente; scheduledAt <= agora; lista crescente
```

## US2 — Tomar / pular / adiar atraso

1. Com dose atrasada visível, **Tomar**.
2. **Esperado**: some de `/doses`; Histórico = Tomada; estoque e
   `takenCount` como numa tomada no horário.
3. Repetir com outra pendente → **Pular**: Histórico = Pulada; estoque
   inalterado.
4. Outra pendente → **Adiar** 10 min no horário atual: some da lista; após
   10 min (ou snooze cujo novo horário já passou) reaparece ou permanece
   conforme o contrato.

## US3 — Ordem e data

1. Duas pendentes (ontem e hoje).
2. **Esperado**: ontem acima de hoje; cada uma com `dd/MM/yyyy` distinto.

## Catch-up sem push

1. Agenda ativa com horário de **hoje já passado** e **sem** ocorrência
   (criar a agenda depois do horário, ou simular `last_activated_at` no
   passado e slot sem linha).
2. Disparar o ciclo do scheduler (até 1 min, ou `scheduler.run()` no teste).
3. **Esperado**: `PENDING` na lista; **nenhum** lembrete extra para esse
   backfill. Slot que já era TAKEN/SKIPPED **não** duplica.

## Negativos

| Caso | Esperado |
|------|----------|
| Horário ainda futuro (não snooze) | Não aparece em PENDING |
| Snooze para o futuro | Some de PENDING; POST take/skip por id ainda 200 |
| Agenda pausada no intervalo | Não nascem slots da pausa após reativar |
| SKIPPED antigo (auto 2h no passado) | Permanece no Histórico; não volta a PENDING |

## Testes automatizados (gate)

```bash
cd backend
./mvnw test -Dtest=DosePendingListTest,DoseSchedulerPersistTest,DoseResourceTest
```

Cobrir FR-001–FR-013 relevantes; nomes podem coincidir com as classes em
[plan.md](./plan.md).
