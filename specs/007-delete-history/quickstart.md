# Quickstart: Exclusão do Histórico de Adesão

**Feature**: `007-delete-history` | **Date**: 2026-08-23

Validação manual + API após implementar plan/tasks. Contratos:
[contracts/openapi.yaml](./contracts/openapi.yaml),
[contracts/ui-historico.md](./contracts/ui-historico.md). Modelo:
[data-model.md](./data-model.md).

## Prerequisites

- Stack no ar (`docker compose` em `deploy/` ou Quarkus + `ng serve` + Postgres)
- Usuário na whitelist com login Google
- Medicamento com agenda e ao menos duas doses resolvidas (tomada e/ou pulada)

## Setup

```bash
# a partir da raiz do repo — conforme quickstart 001
docker compose -f deploy/docker-compose.yml up -d --build
# ou backend Quarkus + frontend ng serve
```

## US1 — Excluir um registro

1. Abrir `/historico` com ≥2 registros (tomada/pulada).
2. Anotar estoque do medicamento e `takenCount` da agenda (via UI ou API).
3. Clicar **Excluir** em um registro → cancelar confirmação.
4. **Esperado**: registro ainda na lista; estoque/contador iguais.
5. Clicar **Excluir** → confirmar.
6. **Esperado**: só aquele registro some; demais permanecem; estoque e
   `takenCount` **iguais** aos valores anotados; medicamento e agenda
   seguem na lista.

### API

```http
DELETE /api/doses/{doseId}
→ 204
GET /api/doses?medicationId={med}
→ sem o id excluído; PENDING (se houver) ainda listáveis por status
```

## US2 — Limpar histórico filtrado / global

1. Ter histórico de **dois** medicamentos.
2. Filtrar por medicamento A → **Limpar histórico** → confirmar.
3. **Esperado**: só registros de A somem; B intacto; estoques/`takenCount`
   inalterados.
4. Remover filtro (Todos) → **Limpar histórico** → confirmar.
5. **Esperado**: nenhum TAKEN/SKIPPED restante do usuário; PENDING (se
   existirem) não afetadas.

### API

```http
DELETE /api/doses?medicationId={medA}
→ 204
DELETE /api/doses
→ 204
```

## US3 — Textos de confirmação

1. Acionar Excluir e Limpar e ler o diálogo antes de cancelar.
2. **Esperado**: menção a permanente + estoque/progresso sem alteração;
   limpeza indica escopo (tudo vs medicamento).

## Negativos / isolamento

| Caso | Esperado |
|------|----------|
| `DELETE /doses/{pendingId}` | 409; dose permanece |
| `DELETE /doses/{idOutroUsuario}` | 404 |
| Segundo `DELETE` do mesmo id | 404 |
| Limpeza com lista vazia | 204; sem erro |

## Testes automatizados (gate)

```bash
cd backend
./mvnw test -Dtest=DoseHistoryDeleteTest,DoseHistoryClearTest
```

(Ajustar nomes se a suíte usar classes diferentes; cobrir FR-001–FR-009.)
