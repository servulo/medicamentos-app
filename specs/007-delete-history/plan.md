# Implementation Plan: Exclusão do Histórico de Adesão

**Branch**: `007-delete-history` | **Date**: 2026-08-23 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/007-delete-history/spec.md`

## Summary

Permitir exclusão permanente de registros do histórico de adesão (doses
`TAKEN`/`SKIPPED`): exclusão individual e limpeza em massa (todos ou filtro
por medicamento). Sem alterar estoque, `takenCount` nem status da agenda.
Medicamento e agenda permanecem. Doses `PENDING` fora do escopo.

Backend: estender `DoseService`/`DoseResource` com `DELETE /doses/{id}` e
`DELETE /doses` (query opcional `medicationId`), apagando `notification_log`
antes da dose (mesmo padrão de cascata 004/006). Frontend: botões na tela
`/historico` com `confirm()` alinhado às exclusões existentes.

Sem migração Flyway — schema inalterado.

## Technical Context

**Language/Version**: Java 21 (Quarkus), TypeScript (Angular standalone)

**Primary Dependencies**: Quarkus REST + Hibernate Panache; Angular forms;
REST Assured (`@QuarkusTest`)

**Storage**: PostgreSQL 16 — sem alteração de schema (V7 é a última migração)

**Testing**: Testes de API obrigatórios para exclusão individual, limpeza
filtrada/global, rejeição de PENDING, isolamento entre usuários e
preservação de estoque/`takenCount`. Validação manual via
[quickstart.md](./quickstart.md). Sem E2E gate.

**Target Platform**: Web + Mobile (PWA responsivo); Docker Compose inalterado

**Project Type**: Web application (frontend + backend + database)

**Performance Goals**: DELETE individual e limpeza de dezenas de registros em
tempo interativo (&lt;3s, alinhado a SC-001)

**Constraints**: Auth/whitelist inalterados; não reverter estoque nem
contador (clarificação 2026-08-23); FKs RESTRICT em `notification_log`
exigem apagar logs antes das doses; só `TAKEN`/`SKIPPED`

**Scale/Scope**: Whitelist pequena; histórico típico de dezenas a centenas
de doses por usuário

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio | Status | Evidência no plano |
|-----------|--------|-------------------|
| I. Propósito medicamentos/lembretes | PASS | Limpeza do acompanhamento de adesão sem quebrar catálogo/agendas |
| II. Camadas Angular ↔ API ↔ Quarkus ↔ PG | PASS | Lógica em `DoseService`; UI consome REST; sem acesso direto ao PG |
| III. Google + whitelist + admin | PASS | Sem alteração de auth/whitelist |
| IV. Testes de API, sem E2E gate | PASS | Novos testes REST Assured; quickstart manual; sem E2E obrigatório |
| V. Mobile+Web, Docker, Ubuntu | PASS | Mesma tela `/historico` responsiva; containers inalterados |

**Pós-Phase 1**: PASS mantido — sem broker/cache/serviço novo; contratos em
[contracts/](./contracts/); complexidade limitada a extensão de
`DoseService`/`DoseResource` + UI de adesão.

## Project Structure

### Documentation (this feature)

```text
specs/007-delete-history/
├── plan.md              # This file
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── openapi.yaml     # delta DELETE doses
│   └── ui-historico.md
└── tasks.md             # /speckit-tasks
```

### Source Code (repository root)

```text
backend/
├── src/main/java/app/medicamentos/
│   ├── dose/
│   │   ├── DoseResource.java    # DELETE /{id}; DELETE collection
│   │   └── DoseService.java     # deleteOne, clearHistory (TAKEN/SKIPPED only)
│   └── notify/                  # notification_log apagado antes da dose
└── src/test/java/app/medicamentos/dose/
    ├── DoseHistoryDeleteTest.java
    └── DoseHistoryClearTest.java

frontend/
├── src/app/
│   ├── core/api/api.ts          # deleteDose; clearDoseHistory
│   └── features/adherence/
│       └── adherence.page.ts    # Excluir por linha; Limpar histórico
```

**Structure Decision**: Estender módulo `dose` e tela `adherence` já
existentes. Sem novos pacotes nem migração.

## Complexity Tracking

> Sem violações constitutivas — tabela não aplicável.
