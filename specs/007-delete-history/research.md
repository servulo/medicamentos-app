# Research: Exclusão do Histórico de Adesão

**Feature**: `007-delete-history` | **Date**: 2026-08-23

## 1. Escopo de status elegíveis

**Decision**: Somente doses com `status ∈ {TAKEN, SKIPPED}` podem ser
excluídas (individual ou em massa). `PENDING` retorna **409** na exclusão
individual e é **ignorada** na limpeza em massa (nunca apagada por este
fluxo).

**Rationale**: A tela de histórico já filtra pendentes; FR-009/FR-010 e
clarificações limitam o escopo ao acompanhamento concluído. Pendentes
continuam em take/skip/snooze e exclusão de agenda/medicamento.

**Alternatives considered**: Permitir apagar PENDING pelo histórico
(contradiz FR-010); soft-delete com flag `hidden` (spec exige permanente e
não restaurável — hard-delete é mais simples e alinhado a 004/006).

## 2. Efeito em estoque e takenCount

**Decision**: Hard-delete do registro **sem** incrementar estoque e **sem**
decrementar `takenCount` / recalcular status da agenda.

**Rationale**: Clarificação explícita da sessão 2026-08-23 (opção B).
Exclusão é limpeza do acompanhamento, não “desfazer tomada”.

**Alternatives considered**: Reverter estoque+contador (rejeitado);
reverter só um dos dois (rejeitado).

## 3. Contratos HTTP

**Decision**:

| Operação | Método | Resposta |
|----------|--------|----------|
| Exclusão individual | `DELETE /doses/{id}` | `204` |
| Limpeza em massa | `DELETE /doses?medicationId={uuid?}` | `204` |

- Sem `medicationId`: remove todas as `TAKEN`/`SKIPPED` do usuário.
- Com `medicationId`: remove só as daquele medicamento (mesmo usuário).
- Id inexistente / outro usuário: `404` (individual).
- Id com status `PENDING`: `409`.
- Limpeza com zero registros elegíveis: `204` (idempotente, sem erro).

**Rationale**: Espelha `DELETE /schedules/{id}` e `DELETE /medications/{id}`;
query `medicationId` reutiliza o mesmo filtro do `GET /doses` da tela.

**Alternatives considered**: `POST /doses/clear` com body (menos idiomático
REST neste projeto); `DELETE` só individual + loop no cliente (pior UX/rede
e risco parcial).

## 4. Cascata de notification_log

**Decision**: Antes de apagar cada `dose_occurrences`, apagar
`notification_log` com `dose_id` correspondente (mesmo padrão de
`MedicationService.delete` / `ScheduleService.delete`).

**Rationale**: FK `REFERENCES dose_occurrences(id)` sem `ON DELETE CASCADE`
(V5); sem limpar logs o DELETE da dose falha.

**Alternatives considered**: Migração para `ON DELETE CASCADE` (desnecessário
para esta feature; fora do escopo mínimo).

## 5. UI e confirmação

**Decision**: Em `/historico` (`adherence.page.ts`):

1. Botão **Excluir** por registro → `confirm()` avisando remoção permanente
   e que estoque/progresso **não** mudam → `DELETE /doses/{id}` → recarregar
   lista.
2. Botão **Limpar histórico** no cabeçalho → `confirm()` com escopo
   (“todo o histórico” vs “deste medicamento”) e mesma nota sobre
   estoque/progresso → `DELETE /doses` (± `medicationId`) → recarregar.
3. Limpar indisponível (ou no-op com mensagem) se a lista filtrada estiver
   vazia.

**Rationale**: FR-010/FR-011; padrão `confirm()` já usado em exclusão de
medicamento/agenda; sem novo design system.

**Alternatives considered**: Modal custom (overkill); exclusão sem
confirmação (rejeitado pela spec).

## 6. Schema / migração

**Decision**: Nenhuma migração Flyway. Persistência continua em
`dose_occurrences` + `notification_log`.

**Rationale**: Hard-delete de linhas existentes; sem novos campos.

**Alternatives considered**: Coluna `deleted_at` (soft-delete) — rejeitada
pela spec (não restaurável; limpeza permanente).
