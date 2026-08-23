# Data Model: Exclusão do Histórico de Adesão

**Feature**: `007-delete-history` | **Date**: 2026-08-23  
**Base**: `specs/001-medication-control/data-model.md`, cascata em
`specs/004-med-delete-cascade/data-model.md` e
`specs/006-agenda-edit-delete/data-model.md`

## Schema changes

Nenhuma alteração de tabela ou coluna. Última migração aplicável: `V7`.

## Entity rules (delta)

### DoseOccurrence (registro de histórico)

| Field | Role na exclusão |
|-------|------------------|
| id | Alvo de `DELETE /doses/{id}` |
| user_id | Escopo de autorização; só o dono exclui |
| medication_id | Filtro da limpeza em massa |
| schedule_id | **Não** usado para cascata inversa — agenda permanece |
| status | Só `TAKEN` e `SKIPPED` elegíveis |

**Exclusão individual** (transação):

1. Localizar dose por `id` + `user_id`; senão **404**.
2. Se `status = PENDING` → **409** (não altera dados).
3. Se `status ∈ {TAKEN, SKIPPED}`:
   - `DELETE notification_log WHERE dose_id = id`
   - `DELETE dose_occurrences WHERE id AND user_id`
4. **Não** alterar `medications.stock_quantity`.
5. **Não** alterar `treatment_schedules.taken_count` nem `status`.

**Limpeza em massa** (transação):

1. Selecionar doses do usuário com `status ∈ {TAKEN, SKIPPED}` e, se
   informado, `medication_id = :medicationId`.
2. Para cada id (ou em bulk SQL equivalente): apagar `notification_log`
   daqueles `dose_id`, depois as `dose_occurrences`.
3. Doses `PENDING` do mesmo usuário/medicamento **permanecem**.
4. Estoque, agendas e contadores **inalterados**.

### TreatmentSchedule (agenda)

Sem mudança de campos. Após exclusão de histórico:

- `taken_count` permanece (mesmo se doses TAKEN foram apagadas).
- `status` permanece (`COMPLETED` não volta a `ACTIVE` por esta feature).

### Medication (catálogo)

Sem mudança. `stock_quantity` não é ajustado ao apagar histórico.

### NotificationLog

Removido em cascata lógica **antes** da dose (FK V5). Sem orphan logs.

## Relationships (pós-exclusão)

```text
User 1──* Medication          (intactos)
Medication 1──* Schedule      (intactos)
Schedule 1──* DoseOccurrence  (TAKEN/SKIPPED removíveis; PENDING intactas)
DoseOccurrence 1──* NotificationLog  (apagados com a dose)
```

## Invariants

- Exclusão de histórico NUNCA remove `medications` nem `treatment_schedules`.
- Exclusão de histórico NUNCA cria, altera ou remove doses `PENDING`.
- Segundo `DELETE /doses/{id}` do mesmo id → **404**.
- Limpeza com zero elegíveis → sucesso sem efeito colateral (**204**).
- Isolamento multi-usuário: filtros sempre incluem `user_id` do autenticado.
