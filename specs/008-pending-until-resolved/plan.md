# Implementation Plan: Doses Pendentes até Confirmação ou Pulo

**Branch**: `008-pending-until-resolved` | **Date**: 2026-09-02 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/008-pending-until-resolved/spec.md`

## Summary

A lista de doses mostra ocorrências **a partir do horário previsto** e as
mantém `PENDING` até o usuário tomar ou pular — inclusive após a virada do
dia. Remove o pulo automático de 2 horas. Completa horários vencidos sem
ocorrência (catch-up), sem push. Adiar para o futuro oculta a dose até o
novo horário. Lista ordenada das mais antigas para as mais recentes.

Backend: `DoseScheduler` (sem auto-skip; catch-up desde `last_activated_at`;
push só no minuto vigente) e `GET /doses?status=PENDING` (só devidas,
`scheduledAt` crescente). Frontend: `/doses` já exibe data/hora; garantir
ordem e copy. Flyway **V8** (`last_activated_at`).

## Technical Context

**Language/Version**: Java 21 (Quarkus), TypeScript (Angular standalone)

**Primary Dependencies**: Quarkus Scheduler + REST + Hibernate Panache;
Angular `DatePipe`; REST Assured (`@QuarkusTest`)

**Storage**: PostgreSQL 16 — V8 adiciona `treatment_schedules.last_activated_at`

**Testing**: Testes de API obrigatórios para: ausência de auto-skip; catch-up
de slots vencidos sem duplicar TAKEN/SKIPPED/PENDING; sem push no backfill;
janela de pausa não preenchida; `GET PENDING` só devidas e ordem crescente;
snooze futuro some da lista e reaparece no horário. Validação manual via
[quickstart.md](./quickstart.md). Sem E2E gate.

**Target Platform**: Web + Mobile (PWA responsivo); Docker Compose inalterado

**Project Type**: Web application (frontend + backend + database)

**Performance Goals**: Lista e ações em tempo interativo (&lt;3s, SC-005);
catch-up de agendas da whitelist em &lt;1 ciclo do scheduler (1 min)

**Constraints**: Auth/whitelist inalterados; não reabrir SKIPPED/TAKEN
históricos; push só no vencimento vigente; fuso `APP_TIMEZONE`; exclusão
de med/agenda continua removendo pendentes (004/006)

**Scale/Scope**: Whitelist pequena; pendências acumuladas de dezenas a
centenas por usuário; catch-up limitado a `last_activated_at` → agora

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio | Status | Evidência no plano |
|-----------|--------|-------------------|
| I. Propósito medicamentos/lembretes | PASS | Lista acionável de tomadas; lembrete no vencimento preservado |
| II. Camadas Angular ↔ API ↔ Quarkus ↔ PG | PASS | Regras no scheduler/`DoseService`; UI só REST; PG só no backend |
| III. Google + whitelist + admin | PASS | Sem alteração de auth/whitelist |
| IV. Testes de API, sem E2E gate | PASS | Novos/ajustados testes REST Assured; quickstart manual |
| V. Mobile+Web, Docker, Ubuntu | PASS | Mesma rota `/doses` responsiva; containers inalterados |

**Pós-Phase 1**: PASS mantido — sem broker/cache/serviço novo; contratos em
[contracts/](./contracts/); complexidade = estender scheduler + listagem +
uma coluna de cursor de ativação (necessária para não preencher pausa).

## Project Structure

### Documentation (this feature)

```text
specs/008-pending-until-resolved/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── openapi.yaml     # delta GET /doses PENDING + scheduler semantics
│   └── ui-doses.md
└── tasks.md             # /speckit-tasks
```

### Source Code (repository root)

```text
backend/
├── src/main/resources/db/migration/
│   └── V8__schedule_last_activated_at.sql
├── src/main/java/app/medicamentos/
│   ├── notify/DoseScheduler.java     # sem auto-skip; catch-up; push só no minuto
│   ├── dose/DoseService.java         # PENDING devidas, order by scheduledAt asc
│   └── schedule/
│       ├── TreatmentScheduleEntity.java
│       └── ScheduleService.java      # set lastActivatedAt create/reativar/recorrência
└── src/test/java/app/medicamentos/
    ├── dose/DosePendingListTest.java
    └── notify/DoseSchedulerPersistTest.java

frontend/
└── src/app/features/doses/doses.page.ts   # copy; ordem vem da API
```

**Structure Decision**: Estender scheduler, `dose` e `schedule` existentes.
Uma migração V8. Sem novos pacotes de aplicação.

## Complexity Tracking

> Sem violações constitutivas — tabela não aplicável.
