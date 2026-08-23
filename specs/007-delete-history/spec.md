# Feature Specification: Exclusão do Histórico de Adesão

**Feature Branch**: `007-delete-history`

**Created**: 2026-08-23

**Status**: Ready for planning

**Input**: User description: "permitir a exclusão do histórico."

## Clarifications

### Session 2026-08-23

- Q: Ao excluir uma dose tomada do histórico, o sistema deve devolver o estoque e reduzir o contador de doses da agenda? → A: Não — só apagar o registro do histórico, sem mudar estoque nem contador.
- Q: Nesta feature, a limpeza em massa do histórico deve entrar no escopo, ou basta a exclusão individual? → A: Incluir limpeza em massa (todos ou filtro por medicamento) além da exclusão individual.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Excluir um registro do histórico (Priority: P1)

Como usuário autorizado, quero remover um registro específico de dose tomada
ou pulada na tela de histórico de adesão, para limpar entradas que eu não
quero mais ver, sem apagar o medicamento nem a agenda e sem alterar estoque
nem o progresso do tratamento.

**Why this priority**: É o núcleo do pedido — hoje o histórico só permite
consulta; a exclusão isolada de um registro não existe (só como efeito
colateral de excluir medicamento ou agenda).

**Independent Test**: Com pelo menos duas doses tomadas/puladas no
histórico, excluir uma após confirmação e verificar que só aquela some da
lista; a outra permanece; medicamento, agenda, estoque e contador de doses
tomadas continuam intactos.

**Acceptance Scenarios**:

1. **Given** o usuário está no histórico de adesão com ao menos um registro
   de dose tomada ou pulada, **When** aciona a exclusão desse registro e
   confirma, **Then** o registro deixa de aparecer no histórico de forma
   permanente.
2. **Given** o usuário inicia a exclusão de um registro, **When** cancela a
   confirmação, **Then** o registro permanece no histórico sem alteração.
3. **Given** dois ou mais registros no histórico, **When** o usuário exclui
   apenas um, **Then** os demais registros, o medicamento e a agenda
   vinculados continuam disponíveis e inalterados.
4. **Given** um registro de dose tomada ou pulada excluído, **When** a
   exclusão é confirmada, **Then** o estoque do medicamento e o contador de
   doses tomadas da agenda permanecem exatamente como estavam antes da
   exclusão.

---

### User Story 2 - Limpar o histórico visível (Priority: P2)

Como usuário autorizado, quero limpar de uma vez todos os registros do
histórico que estou vendo (todos ou filtrados por um medicamento), para
esvaziar o acompanhamento sem excluir um a um.

**Why this priority**: Acelera limpeza em massa; é útil, mas o valor mínimo
já é entregue pela exclusão individual (P1).

**Independent Test**: Com vários registros e filtro por medicamento (e sem
filtro), acionar “limpar histórico”, confirmar e verificar que só os
registros do escopo visível/filtrado desaparecem e que estoque/contadores
não mudam.

**Acceptance Scenarios**:

1. **Given** o histórico exibe registros de vários medicamentos (filtro
   “Todos”), **When** o usuário confirma limpar o histórico, **Then** todos
   os registros de doses tomadas e puladas do usuário deixam de aparecer.
2. **Given** o usuário filtrou o histórico por um medicamento, **When**
   confirma limpar o histórico, **Then** apenas os registros tomados/pulados
   daquele medicamento desaparecem; registros de outros medicamentos
   permanecem.
3. **Given** o usuário inicia a limpeza em massa, **When** cancela a
   confirmação, **Then** nenhum registro é removido.
4. **Given** a limpeza remove doses tomadas e/ou puladas, **When** a ação é
   confirmada, **Then** estoque e contadores de doses tomadas das agendas
   afetadas permanecem inalterados.

---

### User Story 3 - Entender o impacto antes de confirmar (Priority: P3)

Como usuário autorizado, quero ver uma confirmação clara de que a exclusão
é permanente e remove apenas o registro do acompanhamento (sem desfazer
estoque nem progresso do tratamento), para evitar remoção acidental.

**Why this priority**: Reduz erro humano; depende das ações P1/P2 já
existirem.

**Independent Test**: Iniciar exclusão individual e limpeza em massa e
verificar textos de confirmação antes de qualquer remoção.

**Acceptance Scenarios**:

1. **Given** o usuário aciona exclusão de um registro, **When** a
   confirmação é exibida, **Then** o texto deixa claro que a remoção é
   permanente e que apenas o registro some do histórico (estoque e
   contagem do tratamento não mudam).
2. **Given** o usuário aciona limpar histórico, **When** a confirmação é
   exibida, **Then** o texto indica o escopo (todo o histórico ou só o
   medicamento filtrado), o caráter permanente da ação e que estoque e
   progresso do tratamento não são alterados.

### Edge Cases

- Histórico vazio: ações de exclusão individual não aparecem; limpar
  histórico não remove nada (ou fica indisponível) e não gera erro
  confuso.
- Exclusão de dose tomada em agenda com limite N já encerrada: a agenda
  permanece encerrada; o contador de doses tomadas não muda.
- Exclusão de registro cujo medicamento ainda existe: o registro some do
  histórico; medicamento e agenda (se existirem) permanecem; estoque e
  contadores não mudam.
- Dois usuários: a exclusão de um não altera o histórico do outro.
- Filtro por medicamento sem registros: limpeza no filtro não afeta outros
  medicamentos.
- Tentativa de excluir registro inexistente ou de outro usuário: a ação é
  negada sem alterar dados.
- Doses ainda pendentes (não tomadas nem puladas): não fazem parte do
  histórico de adesão desta feature e NÃO são excluídas pelas ações de
  limpeza do histórico.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O sistema MUST permitir que o usuário exclua individualmente
  um registro de dose tomada ou pulada a partir do histórico de adesão,
  após confirmação explícita.
- **FR-002**: O sistema MUST permitir limpar, após confirmação explícita,
  todos os registros de doses tomadas e puladas do usuário no histórico, ou
  somente os do medicamento atualmente filtrado na tela.
- **FR-003**: Após confirmação, a exclusão (individual ou em massa) MUST ser
  permanente: o registro NÃO MUST voltar ao histórico e NÃO MUST ser
  restaurável.
- **FR-004**: Cancelar a confirmação MUST deixar histórico, estoque e
  agendas inalterados.
- **FR-005**: Ao excluir qualquer registro do histórico (dose tomada ou
  pulada), o sistema MUST remover apenas o registro do acompanhamento.
  Estoque do medicamento e contador de doses tomadas da agenda NÃO MUST
  ser alterados. Status da agenda NÃO MUST ser recalculado por causa da
  exclusão.
- **FR-006**: A exclusão do histórico MUST NÃO apagar o medicamento do
  catálogo nem a agenda. Remoção de medicamento ou agenda permanece nos
  fluxos já existentes.
- **FR-007**: A exclusão MUST afetar somente os registros escolhidos (ou o
  escopo da limpeza). Demais registros, medicamentos, agendas, estoques e
  contadores do usuário MUST permanecer intactos.
- **FR-008**: Exclusão MUST respeitar o escopo por usuário: somente o dono
  pode excluir o próprio histórico; tentativa sobre registro de outro
  usuário MUST ser negada sem alterar dados de ninguém.
- **FR-009**: Doses pendentes NÃO MUST ser incluídas nas ações de exclusão
  ou limpeza do histórico de adesão.
- **FR-010**: A confirmação MUST usar linguagem clara sobre permanência da
  remoção e sobre o fato de que estoque e progresso do tratamento não são
  alterados.
- **FR-011**: A feature MUST estar disponível em Mobile e Web na tela de
  histórico de adesão.

### Key Entities

- **Registro de histórico (dose tomada/pulada)**: ocorrência já concluída
  (tomada ou pulada) exibida no acompanhamento; alvo da exclusão nesta
  feature. Removê-lo não reverte efeitos colaterais já aplicados (estoque,
  contagem).
- **Medicamento (catálogo)**: permanece após limpar histórico; estoque NÃO
  é ajustado pela exclusão do histórico.
- **Agenda de tratamento**: permanece após limpar histórico; contador de
  doses tomadas e status NÃO são recalculados pela exclusão do histórico.
- **Dose pendente**: ocorrência ainda não tomada nem pulada; fora do escopo
  de exclusão desta feature.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Em 100% dos casos de teste de exclusão individual confirmada,
  o registro some do histórico em até 3 segundos após a confirmação e não
  reaparece ao recarregar o acompanhamento.
- **SC-002**: Em 100% dos casos com dois ou mais registros, excluir um deixa
  os demais 100% intactos no histórico.
- **SC-003**: Em 100% dos casos de exclusão de dose tomada ou pulada,
  estoque do medicamento e contador de doses tomadas da agenda permanecem
  idênticos aos valores anteriores à exclusão.
- **SC-004**: Em 100% dos cancelamentos de confirmação (individual ou
  limpeza), nenhum registro, estoque ou contador é alterado.
- **SC-005**: Em testes de limpeza com filtro por medicamento, 100% dos
  registros removidos pertencem ao medicamento filtrado e 0% dos registros
  de outros medicamentos são afetados.
- **SC-006**: Pelo menos 90% dos usuários de teste conseguem excluir um
  registro do histórico na primeira tentativa, sem ajuda externa.

## Assumptions

- “Histórico” refere-se à tela de histórico de adesão (doses tomadas e
  puladas), não a logs técnicos do sistema.
- A exclusão pedida é do próprio usuário autenticado e autorizado (whitelist);
  não há exclusão administrativa do histórico de terceiros nesta feature.
- Limpeza em massa respeita o filtro atual da tela (“Todos” ou um
  medicamento).
- Excluir do histórico é limpeza do acompanhamento, não “desfazer tomada”:
  estoque e contagem de tratamento já aplicados permanecem.
- Doses pendentes continuam gerenciáveis apenas pelos fluxos já existentes
  (tomar, pular, adiar, excluir agenda/medicamento).
- Textos de confirmação podem seguir o padrão já usado em exclusões de
  medicamento e agenda (diálogo nativo ou equivalente).
