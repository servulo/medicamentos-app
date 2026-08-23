# Tasks: Exclusão do Histórico de Adesão

**Input**: Design documents from `/specs/007-delete-history/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md

**Tests**: Incluídos testes de API Quarkus (REST Assured) — obrigatórios pela
constitution (Princípio IV) e pelo plan.md. Sem E2E de UI como gate.
Textos de confirmação (US3) são validação manual (`confirm()`).

**Organization**: Setup → Foundational (helpers de purge de log) → US1 → US2
→ US3 → Polish

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete work)
- **[Story]**: US1 / US2 / US3 conforme spec.md
- Include exact file paths in descriptions

## Path Conventions

- Backend: `backend/src/main/java/app/medicamentos/`, testes em `backend/src/test/java/`
- Frontend: `frontend/src/app/`
- Specs: `specs/007-delete-history/`
- OpenAPI canônico: `specs/001-medication-control/contracts/openapi.yaml`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Alinhar contrato desta feature no OpenAPI canônico e confirmar
ausência de migração Flyway

- [x] T001 Merge `DELETE /doses/{doseId}` and `DELETE /doses` (optional `medicationId`) semantics from `specs/007-delete-history/contracts/openapi.yaml` into `specs/001-medication-control/contracts/openapi.yaml` (001 remains canonical; 007 delta stays as change log). Document 204/404/409 for single delete; 204 idempotent clear; note no stock/`takenCount` side effects
- [x] T002 [P] Confirm **no** new Flyway migration (schema unchanged; `V7` is latest) and list touchpoints: `backend/src/main/java/app/medicamentos/dose/DoseService.java`, `DoseResource.java`, `frontend/src/app/features/adherence/adherence.page.ts`, `frontend/src/app/core/api/api.ts`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Helper compartilhado para apagar `notification_log` antes de
doses — bloqueia US1 e US2

**⚠️ CRITICAL**: Nenhuma user story começa antes desta fase

- [x] T003 Add private helper `purgeNotificationLogs(Collection<UUID> doseIds)` (or equivalent) in `backend/src/main/java/app/medicamentos/dose/DoseService.java` that deletes `NotificationLogEntity` rows by `doseId` for each id, matching the pattern in `MedicationService.delete` / `ScheduleService.delete`. Project must compile; helper may be unused until US1

**Checkpoint**: App compila; DELETE de histórico ainda não exposto

---

## Phase 3: User Story 1 - Excluir um registro do histórico (Priority: P1) 🎯 MVP

**Goal**: `DELETE /doses/{id}` remove uma dose `TAKEN`/`SKIPPED` + logs;
estoque e `takenCount` intactos; PENDING → 409; UI com Excluir por linha

**Independent Test**: ≥2 registros no histórico → excluir um após confirmação
→ só aquele some; estoque/`takenCount` iguais; medicamento e agenda intactos

### Tests for User Story 1

> Escrever primeiro; devem **falhar** até T006

- [x] T004 [P] [US1] Add API tests in `backend/src/test/java/app/medicamentos/dose/DoseHistoryDeleteTest.java`: (1) TAKEN → DELETE 204, absent from `GET /doses`, stock unchanged, schedule `takenCount` unchanged; (2) SKIPPED → DELETE 204, stock/`takenCount` unchanged; (3) PENDING → DELETE 409 and dose still GET-able; (4) second DELETE same id → 404; (5) other user DELETE → 404 and owner dose remains; (6) after TAKEN delete, medication and schedule still GET 200

### Implementation for User Story 1

- [x] T005 [US1] Implement `deleteOne(UUID id)` in `backend/src/main/java/app/medicamentos/dose/DoseService.java`: load by id+userId (404); PENDING → 409; TAKEN/SKIPPED → purge notification logs then delete dose; never mutate medication stock or schedule `takenCount`/status (per `specs/007-delete-history/data-model.md`)
- [x] T006 [US1] Add `@DELETE @Path("/{id}")` returning 204 in `backend/src/main/java/app/medicamentos/dose/DoseResource.java` delegating to `DoseService.deleteOne`
- [x] T007 [P] [US1] Add `deleteDose(id: string)` in `frontend/src/app/core/api/api.ts` calling `DELETE ${base}/doses/${id}`
- [x] T008 [US1] Add per-row **Excluir** button in `frontend/src/app/features/adherence/adherence.page.ts`: `confirm()` with permanente + estoque/progresso não mudam (per `specs/007-delete-history/contracts/ui-historico.md`); cancel → no API; confirm → `deleteDose` then `load()`

**Checkpoint**: US1 validável via `DoseHistoryDeleteTest` e manualmente em
`/historico`; limpeza em massa ainda indisponível até US2

---

## Phase 4: User Story 2 - Limpar o histórico visível (Priority: P2)

**Goal**: `DELETE /doses?medicationId=` limpa TAKEN/SKIPPED (global ou
filtrado); PENDING intactas; UI **Limpar histórico**

**Independent Test**: Histórico de 2 medicamentos → limpar filtro A → só A
some; limpar Todos → nenhum TAKEN/SKIPPED restante; estoque/`takenCount`
inalterados

### Tests for User Story 2

> Escrever primeiro; devem **falhar** até T011

- [x] T009 [P] [US2] Add API tests in `backend/src/test/java/app/medicamentos/dose/DoseHistoryClearTest.java`: (1) two meds with TAKEN/SKIPPED → `DELETE /doses?medicationId=A` 204 removes only A history, B intact; (2) `DELETE /doses` 204 removes all caller TAKEN/SKIPPED; (3) PENDING of same med remain after clear; (4) clear with no matching rows → 204; (5) stock and `takenCount` unchanged after clear; (6) other user history untouched when caller clears

### Implementation for User Story 2

- [x] T010 [US2] Implement `clearHistory(UUID medicationIdOrNull)` in `backend/src/main/java/app/medicamentos/dose/DoseService.java`: select caller doses with status TAKEN/SKIPPED (± medicationId); purge logs; delete doses; leave PENDING and all schedules/medications unchanged
- [x] T011 [US2] Add collection `@DELETE` on `/doses` with optional `@QueryParam("medicationId")` returning 204 in `backend/src/main/java/app/medicamentos/dose/DoseResource.java` (must not conflict with `DELETE /{id}`; collection method on class path without `{id}`)
- [x] T012 [P] [US2] Add `clearDoseHistory(medicationId?: string)` in `frontend/src/app/core/api/api.ts` calling `DELETE ${base}/doses` with optional query param
- [x] T013 [US2] Add **Limpar histórico** control in `frontend/src/app/features/adherence/adherence.page.ts`: disabled/hidden when list empty; confirm text includes scope (Todos vs medicamento filtrado) + permanente + estoque/progresso; cancel → no API; confirm → `clearDoseHistory(medicationId||undefined)` then `load()`

**Checkpoint**: US1 e US2 funcionam via API e UI; textos finais afinados na US3

---

## Phase 5: User Story 3 - Entender o impacto antes de confirmar (Priority: P3)

**Goal**: Confirmações individuais e em massa deixam explícitos escopo,
permanência e ausência de efeito em estoque/progresso (FR-010)

**Independent Test**: Acionar Excluir e Limpar, cancelar, e verificar textos
antes de qualquer remoção

### Implementation for User Story 3

- [x] T014 [US3] Review and align `confirm()` copy in `frontend/src/app/features/adherence/adherence.page.ts` with `specs/007-delete-history/contracts/ui-historico.md` (individual + both clear scopes); ensure cancel path never calls API (smoke via quickstart US3)

**Checkpoint**: Todas as user stories independentemente validáveis

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Validação cruzada e consistência documental

- [x] T015 [P] Run `DoseHistoryDeleteTest` and `DoseHistoryClearTest` (and ensure existing `DoseHistoryTest` / dose suite still pass) from `backend/` via Maven
- [x] T016 Execute manual scenarios in `specs/007-delete-history/quickstart.md` (US1–US3 + negativos) against running stack
- [x] T017 [P] Confirm OpenAPI canonical `specs/001-medication-control/contracts/openapi.yaml` matches implemented DELETE behaviors and cross-check `specs/007-delete-history/contracts/openapi.yaml` delta notes

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Sem dependências
- **Foundational (Phase 2)**: Depende do Setup — **bloqueia** todas as stories
- **US1 (Phase 3)**: Após Foundational — MVP
- **US2 (Phase 4)**: Após Foundational; idealmente após US1 (reutiliza helper e padrão UI); independentemente testável na API
- **US3 (Phase 5)**: Após US1+US2 (precisa dos botões/confirm já existentes)
- **Polish (Phase 6)**: Após stories desejadas

### User Story Dependencies

- **US1 (P1)**: Após Phase 2 — sem dependência de outras stories
- **US2 (P2)**: Após Phase 2 — API independente; UI compartilha `adherence.page.ts` com US1
- **US3 (P3)**: Depende de textos/controles de US1 e US2

### Within Each User Story

- Testes API primeiro (devem falhar) → service → resource → frontend API → UI
- Story completa antes da próxima prioridade (recomendado)

### Parallel Opportunities

- T001 ∥ T002 (Setup)
- T004 testes US1 enquanto se prepara T005 (após T003)
- T007 ∥ T005/T006 (frontend client vs backend, arquivos distintos)
- T009 ∥ preparação T010 (após US1 estável)
- T012 ∥ T010/T011
- T015 ∥ T017 no Polish

---

## Parallel Example: User Story 1

```bash
# Após T003:
Task: "T004 DoseHistoryDeleteTest.java"
# Em paralelo ao backend, após contrato estável:
Task: "T007 deleteDose in api.ts"
# Sequencial backend:
Task: "T005 deleteOne in DoseService.java"
Task: "T006 DELETE in DoseResource.java"
Task: "T008 Excluir button in adherence.page.ts"
```

---

## Parallel Example: User Story 2

```bash
Task: "T009 DoseHistoryClearTest.java"
Task: "T012 clearDoseHistory in api.ts"
# Sequencial:
Task: "T010 clearHistory in DoseService.java"
Task: "T011 DELETE collection in DoseResource.java"
Task: "T013 Limpar histórico in adherence.page.ts"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1 Setup
2. Phase 2 Foundational (T003)
3. Phase 3 US1 (T004–T008)
4. **STOP**: validar `DoseHistoryDeleteTest` + exclusão manual em `/historico`
5. Demo MVP

### Incremental Delivery

1. Setup + Foundational → base pronta
2. US1 → MVP exclusão individual
3. US2 → limpeza em massa
4. US3 → textos de confirmação
5. Polish → quickstart + suite Maven

### Parallel Team Strategy

1. Setup + Foundational juntos
2. Dev A: US1 backend+UI; Dev B: pode adiantar T009/T012 após contrato
3. Integrar US2 na mesma tela `adherence.page.ts` com cuidado de conflitos

---

## Notes

- [P] = arquivos distintos, sem dependência de trabalho incompleto
- Sem migração Flyway; hard-delete apenas TAKEN/SKIPPED
- Nunca reverter estoque ou `takenCount` (clarificação 2026-08-23)
- Constitution: testes de API obrigatórios; sem gate E2E
- Commit após cada task ou grupo lógico
- Parar em qualquer checkpoint para validar a story isoladamente
