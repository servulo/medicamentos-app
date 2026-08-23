# UI Contract: Histórico de Adesão — exclusão

**Feature**: `007-delete-history` | **Date**: 2026-08-23  
**Route**: `/historico` (`AdherencePage`)

## Layout (delta)

Manter cabeçalho atual (título + filtro de medicamento). Acrescentar:

| Elemento | Onde | Comportamento |
|----------|------|----------------|
| Botão **Limpar histórico** | Cabeçalho / área do filtro | Visível; habilitado quando há ≥1 item na lista carregada; ao clicar → confirmação → `DELETE /doses` (± `medicationId` do filtro) → `load()` |
| Botão **Excluir** | Em cada `article`/linha de dose | Ao clicar → confirmação → `DELETE /doses/{id}` → `load()` |

Lista continua mostrando só `TAKEN`/`SKIPPED` (filtro client-side atual ou
equivalente via query `status` se já suportado).

## Confirmações (texto mínimo)

### Exclusão individual

Deve comunicar:

1. Remoção **permanente** do registro.
2. Estoque e progresso do tratamento (**não** mudam).

Exemplo aceitável (diálogo nativo `confirm`):

> Remover este registro do histórico de forma permanente? O estoque e o
> progresso do tratamento não serão alterados.

Cancelar → nenhuma chamada API.

### Limpeza em massa

Deve comunicar:

1. Escopo: **todo o histórico** (filtro “Todos” / `medicationId` vazio) **ou**
   **apenas o medicamento filtrado** (nome ou “este medicamento”).
2. Remoção permanente.
3. Estoque e progresso **não** mudam.

Exemplo (filtro Todos):

> Limpar TODO o histórico de adesão de forma permanente? O estoque e o
> progresso do tratamento não serão alterados.

Exemplo (filtro medicamento X):

> Limpar o histórico de “{nome}” de forma permanente? O estoque e o
> progresso do tratamento não serão alterados.

## Estados

| Estado | UI |
|--------|-----|
| Lista vazia | Sem botões Excluir; Limpar desabilitado ou oculto |
| Após exclusão/limpeza | Lista atualizada; sem toast obrigatório |
| Erro API (4xx/5xx) | Mensagem breve ou `alert` / padrão do app; lista pode permanecer |

## Fora de escopo UI

- Desfazer após exclusão.
- Soft-delete / lixeira.
- Edição de status da dose (tomar/pular) nesta tela.
- Exclusão de medicamento ou agenda a partir do histórico.
