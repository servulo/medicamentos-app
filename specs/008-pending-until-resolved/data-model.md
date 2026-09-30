# Data Model: Doses Pendentes até Confirmação ou Pulo

**Feature**: `008-pending-until-resolved` | **Date**: 2026-09-02  
**Base**: `specs/001-medication-control/data-model.md`  
**Última migração anterior**: `V7`

## Schema changes

### V8 — `treatment_schedules.last_activated_at`

```sql
ALTER TABLE treatment_schedules
  ADD COLUMN last_activated_at TIMESTAMP WITH TIME ZONE;

UPDATE treatment_schedules SET last_activated_at = created_at;

ALTER TABLE treatment_schedules
  ALTER COLUMN last_activated_at SET NOT NULL;
```

`DoseOccurrence`: sem mudança de colunas. Transições de 001 deixam de incluir
auto `PENDING → SKIPPED` por atraso.

## Entity rules (delta)

### TreatmentSchedule

| Field | Role nesta feature |
|-------|--------------------|
| status | Catch-up só se `ACTIVE` |
| days_of_week / times_of_day | Slots candidatos (fuso do ambiente) |
| created_at | Existência da agenda; backfill inicial do cursor |
| last_activated_at | Início inclusive do catch-up; não gera slot anterior |
| updated_at | Sem mudança de significado |

**Cursor `last_activated_at`:**

| Evento | Valor |
|--------|--------|
| POST criar agenda | `now` (= `created_at`) |
| PATCH → `ACTIVE` (de PAUSED/CANCELLED/COMPLETED) | `now` |
| PATCH que altera dias ou horários | `now` (após purgar PENDING, 006) |
| Pausar / completar por N / PATCH só qty/duração | inalterado |

### DoseOccurrence

| Field | Role |
|-------|------|
| original_scheduled_at | Identidade do slot; catch-up não insere se já existe linha com mesmo `schedule_id` + este instante |
| scheduled_at | Horário vigente (após snooze). Lista PENDING exige `<= now` |
| status | `PENDING` permanece até take/skip (ou delete em cascata). Sem auto-skip |

**Transições:**

```text
(não existe) --catch-up ou minuto vigente--> PENDING
PENDING --take--> TAKEN
PENDING --skip--> SKIPPED
PENDING --snooze--> PENDING (scheduled_at += 10|30|60)
PENDING --delete med/agenda--> linha removida
```

Não há `PENDING → SKIPPED` pelo relógio.

**Catch-up (por agenda ACTIVE, transação do scheduler):**

1. `from = last_activated_at` truncado ao minuto; `to = now` truncado ao minuto.
2. Para cada data local no intervalo, se o ISO day ∈ `days_of_week`, para cada
   `times_of_day`: `target = data+hora no APP_TIMEZONE`.
3. Se `target < from` ou `target > to`, pular.
4. Se já existe ocorrência com esse `schedule_id` + `original_scheduled_at`,
   pular (qualquer status).
5. Inserir `PENDING` com `scheduled_at = original_scheduled_at = target`.
6. Não registrar push / `notification_log` neste insert.

**Push:** apenas `PENDING` com `scheduled_at` no minuto corrente (após
materializar). Snooze futuro dispara quando esse novo `scheduled_at` vencer.

### NotificationLog

Sem schema novo. Não é criado no catch-up de atraso.

## Listagem

| Query | Filtro extra | Ordem |
|-------|--------------|--------|
| `GET /doses?status=PENDING` | `user_id` + `scheduled_at <= now` | `scheduled_at ASC` |
| `GET /doses` (sem PENDING) | inalterado | `scheduled_at DESC` |

## Invariants

- Nenhuma dose `PENDING` vira `SKIPPED` só pela passagem do tempo.
- Catch-up nunca duplica um slot (`schedule_id`, `original_scheduled_at`).
- Catch-up nunca cria slot com `target < last_activated_at` nem agenda não `ACTIVE`.
- SKIPPED/TAKEN existentes não voltam a PENDING.
- Isolamento: scheduler materializa por agenda (já tem `user_id`); listagem
  continua filtrada pelo caller.
