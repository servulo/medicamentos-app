# Tasks: Doses Pendentes até Confirmação ou Pulo

**Input**: Design documents from `/specs/008-pending-until-resolved/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md

**Tests**: Incluídos testes de API Quarkus (REST Assured) — obrigatórios pela
constitution (Princípio IV) e pelo plan.md. Sem E2E de UI como gate.

**Organization**: Setup → Foundational (V8 + cursor de ativação) → US1 → US2
→ US3 → Polish

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete work)
- **[Story]**: US1 / US2 / US3 conforme spec.md
- Include exact file paths in descriptions

## Path Conventions

- Backend: `backend/src/main/java/app/medicamentos/`, testes em `backend/src/test/java/`
- Frontend: `frontend/src/app/`
- Specs: `specs/008-pending-until-resolved/`
- OpenAPI canônico: `specs/001-medication-control/contracts/openapi.yaml`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Alinhar contrato GET `/doses` e criar migração V8

- [x] T001 Merge `GET /doses?status=PENDING` semantics (only `scheduledAt <= now`, order `scheduledAt` ASC; other list calls keep DESC) from `specs/008-pending-until-resolved/contracts/openapi.yaml` into `specs/001-medication-control/contracts/openapi.yaml` (001 remains canonical; 008 delta stays as change log). Document scheduler notes (no auto-skip; catch-up without push) in the canonical description or a short comment block
- [x] T002 [P] Add Flyway `backend/src/main/resources/db/migration/V8__schedule_last_activated_at.sql`: `last_activated_at timestamptz` on `treatment_schedules`, backfill from `created_at`, then `NOT NULL` (per `specs/008-pending-until-resolved/data-model.md`)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Persistir e atualizar `last_activated_at` — bloqueia catch-up
correto (pausa / reativação / nova recorrência)

**⚠️ CRITICAL**: Nenhuma user story começa antes desta fase

- [x] T003 Map `lastActivatedAt` on `backend/src/main/java/app/medicamentos/schedule/TreatmentScheduleEntity.java` (`@Column(name = "last_activated_at")`, not null)
- [x] T004 Set `lastActivatedAt = now` in `backend/src/main/java/app/medicamentos/schedule/ScheduleService.java` on create, on status transition to `ACTIVE`, and when recurrence (days or times) changes; do not change it on pause, complete-by-N, or quantity/duration-only PATCH (per `specs/008-pending-until-resolved/data-model.md`)

**Checkpoint**: App compila com V8; auto-skip e catch-up ainda não mudaram

---

## Phase 3: User Story 1 - Ver a dose na lista a partir do horário até eu decidir (Priority: P1) 🎯 MVP

**Goal**: Sem pulo automático; catch-up de slots vencidos sem ocorrência e
sem push; `GET ?status=PENDING` só devidas; item permanece após 2h e virada
do dia

**Independent Test**: Agenda ativa com horário já chegado → abrir `/doses`
agora, depois de >2h e no dia seguinte sem tomar/pular → a mesma ocorrência
continua pendente; futuro não aparece; lacunas vencidas são criadas

### Tests for User Story 1

> Escrever primeiro; devem **falhar** até T007–T008

- [x] T005 [P] [US1] Add API tests in `backend/src/test/java/app/medicamentos/notify/DoseSchedulerPersistTest.java`: (1) PENDING with `scheduledAt` >2h ago stays PENDING after `scheduler.run()` (not SKIPPED); (2) ACTIVE schedule with a due slot since `last_activated_at` and no occurrence → PENDING created; (3) existing TAKEN/SKIPPED/PENDING for that `originalScheduledAt` is not duplicated; (4) catch-up insert creates **zero** `notification_log` rows for that dose; (5) paused interval then reactivate → no slots inside the pause; (6) slot before `last_activated_at` is not created
- [x] T006 [P] [US1] Add API tests in `backend/src/test/java/app/medicamentos/dose/DosePendingListTest.java`: (1) due PENDING appears in `GET /doses?status=PENDING`; (2) PENDING with future `scheduledAt` is absent from that GET; (3) past-due PENDING still listed; (4) other user’s PENDING never listed

### Implementation for User Story 1

- [x] T007 [US1] Update `backend/src/main/java/app/medicamentos/notify/DoseScheduler.java`: remove auto-skip of PENDING after 2h; catch-up ACTIVE schedules from `last_activated_at` through now (APP_TIMEZONE, unique on `scheduleId`+`originalScheduledAt`); keep push only for PENDING whose `scheduledAt` is the current minute (per `specs/008-pending-until-resolved/research.md`)
- [x] T008 [US1] In `backend/src/main/java/app/medicamentos/dose/DoseService.java` `list(...)`, when `status == PENDING` filter `scheduledAt <= now` (caller `userId` unchanged); leave non-PENDING listing order as DESC until US3
- [x] T009 [P] [US1] Update subtitle copy in `frontend/src/app/features/doses/doses.page.ts` per `specs/008-pending-until-resolved/contracts/ui-doses.md` (lista inclui horário vencido/atrasado até Tomar ou Pular)

**Checkpoint**: US1 validável via `DoseSchedulerPersistTest`, `DosePendingListTest`
e `/doses`; take/skip/snooze de atraso e ordem ASC na US2/US3

---

## Phase 4: User Story 2 - Confirmar, pular ou adiar uma dose atrasada (Priority: P1)

**Goal**: Tomar, pular e adiar funcionam em dose atrasada (inclusive outro
dia); snooze para o futuro some da lista até o novo horário

**Independent Test**: Pendente atrasada → tomar (estoque/`takenCount` como
no horário), pular (sem estoque), adiar 10/30/60 (some se o novo horário é
futuro; permanece se o novo horário já passou)

### Tests for User Story 2

> Escrever primeiro; devem **falhar** se take/skip ganharem guarda de
> “só no horário” ou se snooze futuro continuar no GET PENDING

- [x] T010 [P] [US2] Add API tests in `backend/src/test/java/app/medicamentos/dose/DoseOverdueActionTest.java`: (1) overdue PENDING take → 200 TAKEN, stock and `takenCount` increment; (2) overdue skip → 200 SKIPPED, stock unchanged; (3) snooze 10/30/60 on due PENDING → if new `scheduledAt` in the future, absent from `GET ?status=PENDING` but still skippable by id; (4) snooze on very overdue dose whose new time is still past → still listed; (5) resolving one overdue leaves the other PENDING

### Implementation for User Story 2

- [x] T011 [US2] Keep `take`/`skip`/`snooze` in `backend/src/main/java/app/medicamentos/dose/DoseService.java` without rejecting overdue `scheduledAt`; confirm `frontend/src/app/features/doses/doses.page.ts` still `reload()` after `act` so snooze futuro some da lista (per `specs/008-pending-until-resolved/contracts/ui-doses.md`)

**Checkpoint**: US1+US2 via API e `/doses`; ordem das datas na US3

---

## Phase 5: User Story 3 - Distinguir doses de hoje das que ficaram para trás (Priority: P2)

**Goal**: Lista das mais antigas para as mais recentes; cada item com
data e hora (`dd/MM/yyyy HH:mm`)

**Independent Test**: Uma pendente de ontem e uma de hoje → ontem no topo;
datas distintas visíveis

### Tests for User Story 3

> Escrever primeiro; devem **falhar** até T013 se a ordem ainda for DESC

- [x] T012 [P] [US3] Add API tests in `backend/src/test/java/app/medicamentos/dose/DosePendingOrderTest.java`: two caller PENDING with different `scheduledAt` both due → `GET /doses?status=PENDING` returns oldest first; mixed TAKEN/SKIPPED GET without PENDING status remains newest-first

### Implementation for User Story 3

- [x] T013 [US3] Order `GET ?status=PENDING` by `scheduledAt ASC` in `backend/src/main/java/app/medicamentos/dose/DoseService.java`; do not reverse the non-PENDING (histórico) DESC order
- [x] T014 [US3] Keep `DatePipe` `'dd/MM/yyyy HH:mm'` and do **not** client-sort `items` in `frontend/src/app/features/doses/doses.page.ts` (API order is source of truth per `specs/008-pending-until-resolved/contracts/ui-doses.md`)

**Checkpoint**: Todas as user stories independentemente validáveis

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Suite Maven, quickstart e contrato canônico

- [x] T015 [P] Run `DoseSchedulerPersistTest`, `DosePendingListTest`, `DoseOverdueActionTest`, `DosePendingOrderTest`, and existing `DoseResourceTest` from `backend/` via Maven; fix regressions (existing tests that expected auto-skip must follow FR-003)
- [x] T016 Execute manual scenarios in `specs/008-pending-until-resolved/quickstart.md` (US1–US3, catch-up, negativos) against running stack
- [x] T017 [P] Confirm canonical `specs/001-medication-control/contracts/openapi.yaml` matches implemented PENDING list behavior and cross-check `specs/008-pending-until-resolved/contracts/openapi.yaml`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Sem dependências
- **Foundational (Phase 2)**: Depende do Setup (T002 antes de T003) — **bloqueia** todas as stories
- **US1 (Phase 3)**: Após Foundational — MVP
- **US2 (Phase 4)**: Após Foundational; precisa do PENDING persistente (US1) para atraso real
- **US3 (Phase 5)**: Após US1 (precisa de várias devidas); T013 no mesmo `DoseService.java` que T008
- **Polish (Phase 6)**: Após stories desejadas

### User Story Dependencies

- **US1 (P1)**: Após Phase 2 — sem dependência de US2/US3
- **US2 (P1)**: Após US1 (auto-skip removido + filtro de devidas)
- **US3 (P2)**: Após US1 (T013 completa a ordem no mesmo `list`)

### Within Each User Story

- Testes API primeiro (devem falhar) → scheduler/service → UI
- T007 antes de T008 não é obrigatório (arquivos distintos)
- T008 antes de T013 (mesmo método `list`)
- T009 antes de T014 se ambos tocarem `doses.page.ts` no mesmo momento

### Parallel Opportunities

- T001 ∥ T002 (Setup)
- T005 ∥ T006 (testes US1)
- T008 ∥ T009 (backend list vs copy UI)
- T010 pode ser escrito em paralelo após US1 estável
- T012 ∥ preparação T013
- T015 ∥ T017 no Polish

---

## Parallel Example: User Story 1

```bash
# Após T004:
Task: "T005 DoseSchedulerPersistTest.java"
Task: "T006 DosePendingListTest.java"
# Sequencial backend:
Task: "T007 DoseScheduler.java"
Task: "T008 DoseService.java list PENDING due"
# Paralelo UI:
Task: "T009 doses.page.ts copy"
```

---

## Parallel Example: User Story 2

```bash
Task: "T010 DoseOverdueActionTest.java"
Task: "T011 DoseService take/skip/snooze + doses.page.ts reload"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1 Setup
2. Phase 2 Foundational (T003–T004)
3. Phase 3 US1 (T005–T009)
4. **STOP**: validar testes US1 + `/doses` após 2h / virada do dia
5. Demo MVP (lista deixa de esvaziar sozinha)

### Incremental Delivery

1. Setup + Foundational → cursor V8
2. US1 → MVP persistência + catch-up
3. US2 → ações em atraso + snooze some
4. US3 → ordem antiga→nova
5. Polish → Maven + quickstart

### Parallel Team Strategy

1. Setup + Foundational juntos
2. Dev A: US1 scheduler+list; Dev B: pode adiantar T010 após filtro PENDING
3. T008/T013 no mesmo `DoseService.java` — um dono só

---

## Notes

- [P] = arquivos distintos, sem dependência de trabalho incompleto
- V8 é obrigatória; não reabrir TAKEN/SKIPPED históricos
- Catch-up sem push; push só no minuto vigente
- Constitution: testes de API obrigatórios; sem gate E2E
- Commit após cada task ou grupo lógico
- Parar em qualquer checkpoint para validar a story isoladamente
