# Feature Specification: Doses Pendentes até Confirmação ou Pulo

**Feature Branch**: `008-pending-until-resolved`

**Created**: 2026-09-02

**Status**: Implemented

**Input**: User description: "A lista de doses deve exibir as doses a partir do horário e até ser confirmada ou pulada, mesmo que o dia passe."

## Clarifications

### Session 2026-09-02

- Q: Se o horário da dose já passou e ela nunca chegou a aparecer na lista (por exemplo, o sistema estava indisponível naquele minuto), ela deve surgir como pendente assim que o sistema voltar? → A: Sim: criar e mostrar como pendente cada horário já vencido que ainda não tiver ocorrência.
- Q: Depois de adiar uma dose para um horário que ainda não chegou, ela deve continuar na lista ou sumir até esse novo horário? → A: Sumir da lista até o novo horário chegar; depois reaparece como pendente.
- Q: Com várias doses pendentes (hoje e de dias anteriores), em que ordem a lista deve aparecer? → A: Mais antigas primeiro (as mais atrasadas no topo).
- Q: Quando o sistema cria de uma vez várias doses atrasadas que tinham faltado, deve enviar lembrete no celular para cada uma delas? → A: Não notificar as atrasadas criadas depois; lembrete só no horário em que a dose vence de fato.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ver a dose na lista a partir do horário até eu decidir (Priority: P1)

Como usuário autorizado, quero que cada dose apareça na lista de doses a
partir do horário previsto e continue visível até eu confirmar a tomada ou
marcar como pulada, inclusive se o dia já tiver virado, para poder registrar
o que tomei (ou pulei) quando eu de fato for à lista — e não perder a
ocorrência só porque o relógio avançou.

**Why this priority**: É o problema atual: a lista esvazia sozinha depois de
um tempo, mesmo sem ação do usuário. Sem isso, o registro de tomada deixa
de ser confiável.

**Independent Test**: Com uma agenda ativa cujo horário já chegou, abrir a
lista de doses imediatamente, depois de algumas horas e no dia seguinte,
sem ter tomado nem pulado: a mesma ocorrência permanece na lista até o
usuário agir.

**Acceptance Scenarios**:

1. **Given** uma agenda ativa cujo horário previsto já chegou e a dose
   ainda não foi tomada nem pulada, **When** o usuário abre a lista de
   doses, **Then** essa ocorrência aparece na lista com data e horário
   previstos visíveis.
2. **Given** uma dose pendente cujo horário previsto já passou há mais de
   duas horas, **When** o usuário abre a lista de doses, **Then** a
   ocorrência continua pendente na lista (não some e não vira pulada
   sozinha).
3. **Given** uma dose pendente cujo horário previsto foi em um dia
   anterior (o calendário já virou), **When** o usuário abre a lista de
   doses, **Then** a ocorrência continua na lista, identificável pela data
   original, até ser confirmada ou pulada.
4. **Given** uma dose cujo horário previsto ainda não chegou, **When** o
   usuário abre a lista de doses, **Then** essa ocorrência futura NÃO
   aparece na lista.
5. **Given** uma agenda ativa com um ou mais horários já vencidos e sem
   ocorrência correspondente (sistema indisponível no minuto, agenda
   criada depois do horário de hoje, etc.), **When** o sistema volta a
   processar as doses, **Then** cada um desses horários vencidos passa a
   existir como pendente e aparece na lista, sem duplicar slot que já
   tenha tomada, pulo ou pendência, e SEM enviar lembrete no celular por
   essas ocorrências atrasadas recém-criadas.

---

### User Story 2 - Confirmar, pular ou adiar uma dose atrasada (Priority: P1)

Como usuário autorizado, quero tomar, pular ou adiar uma dose que já passou
do horário (inclusive de ontem), da mesma forma que faria no horário
previsto, para manter o acompanhamento alinhado ao que realmente aconteceu.

**Why this priority**: Ver a dose atrasada só tem valor se as ações
continuarem disponíveis. Sem isso a lista vira um recado inútil.

**Independent Test**: Com uma dose pendente de um horário já ultrapassado
(incluindo dia anterior), executar tomar, pular e adiar e verificar o mesmo
efeito de uma dose “no horário”.

**Acceptance Scenarios**:

1. **Given** uma dose pendente atrasada (horário já passou, inclusive em
   outro dia), **When** o usuário confirma a tomada, **Then** a ocorrência
   deixa a lista de doses, passa a constar no histórico como tomada, e o
   estoque e o progresso da agenda são atualizados como em qualquer tomada.
2. **Given** uma dose pendente atrasada, **When** o usuário marca como
   pulada, **Then** a ocorrência deixa a lista de doses e passa a constar
   no histórico como pulada, sem consumir estoque nem o limite de doses
   tomadas.
3. **Given** uma dose pendente atrasada, **When** o usuário adianta 10, 30
   ou 60 minutos para um horário ainda futuro, **Then** a ocorrência some
   da lista até esse novo horário; ao chegar o horário, reaparece como
   pendente e o usuário pode tomar, pular ou adiar de novo. Se o novo
   horário já estiver no passado (adiamento curto sobre dose muito
   atrasada), ela permanece na lista com o novo horário.
4. **Given** duas ou mais doses pendentes atrasadas do mesmo ou de
   medicamentos diferentes, **When** o usuário resolve apenas uma, **Then**
   as demais continuam na lista até cada uma ser confirmada ou pulada.

---

### User Story 3 - Distinguir doses de hoje das que ficaram para trás (Priority: P2)

Como usuário autorizado, quero identificar com clareza a data e o horário
de cada item da lista, para não confundir a dose de agora com uma que ficou
pendente de outro dia.

**Why this priority**: Com várias pendências acumuladas, a data é o que
evita tomar/pular a ocorrência errada. Depende da lista já persistir (P1).

**Independent Test**: Com ao menos uma dose pendente de hoje e uma de um
dia anterior, abrir a lista e conferir que cada item mostra data e horário
distintos e corretos.

**Acceptance Scenarios**:

1. **Given** doses pendentes com horários previstos em datas diferentes,
   **When** o usuário abre a lista, **Then** cada item exibe a data e o
   horário previstos daquela ocorrência (não só o relógio do dia atual), e
   a lista está ordenada das mais antigas para as mais recentes (as mais
   atrasadas no topo).
2. **Given** uma dose adiada cujo novo horário já chegou (ou já passou),
   **When** o usuário vê a lista, **Then** o horário exibido é o horário
   vigente após o adiamento.

### Edge Cases

- Várias doses pendentes acumuladas (vários dias, vários horários, vários
  medicamentos): todas permanecem na lista até ação do usuário em cada uma.
- Dose adiada para um horário ainda futuro (inclusive após a virada do
  dia): some da lista até o novo horário; não é tomada nem pulada só por
  ter sido adiada. Ao chegar o novo horário, reaparece pendente.
- Agenda pausada, concluída ou cancelada: ocorrências já pendentes
  continuam na lista até o usuário tomar ou pular; não surgem novas doses
  enquanto a agenda não estiver ativa. Excluir medicamento ou agenda
  continua removendo as ocorrências ligadas, como já ocorre hoje.
- Doses já registradas como tomadas ou puladas (incluindo as que o sistema
  marcou automaticamente como puladas no passado): permanecem no histórico
  e NÃO voltam à lista de pendentes.
- Dois usuários: a lista de um não inclui pendências do outro.
- Lista vazia: só quando o usuário não tem nenhuma ocorrência pendente cujo
  horário previsto já chegou e ainda não foi tomada nem pulada.
- Horário previsto exatamente “agora”: a dose passa a poder aparecer na
  lista a partir desse instante; não antes.
- Horários vencidos sem ocorrência: o sistema completa a lacuna criando
  a pendência (dias anteriores incluídos, não só o dia corrente), desde
  que a agenda estivesse ativa e já existisse naquele instante. Não cria
  slots de antes da agenda existir, nem enquanto ela estava pausada,
  concluída ou cancelada. Não cria segunda ocorrência se o slot já tiver
  tomada, pulo ou pendência. Completar atraso NÃO dispara lembrete no
  celular; o aviso continua só quando a dose vence no horário.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: A lista de doses MUST exibir somente ocorrências pendentes
  cujo horário previsto vigente (incluindo após adiamento) já chegou ou já
  passou. Uma dose adiada para um instante ainda futuro MUST sair da lista
  até esse instante; MUST reaparecer como pendente quando o novo horário
  chegar ou já tiver passado.
- **FR-002**: Uma ocorrência pendente cujo horário vigente já chegou MUST
  permanecer na lista de doses até o usuário confirmá-la como tomada ou
  marcá-la como pulada. A passagem do tempo, a virada do dia e o simples
  fato de o horário já ter passado NÃO MUST remover a ocorrência da lista
  nem alterá-la para pulada. Adiar para o futuro MUST apenas ocultá-la até
  o novo horário (FR-001), sem resolvê-la.
- **FR-003**: O sistema MUST NÃO marcar automaticamente uma dose como pulada
  só porque transcorreu um intervalo após o horário previsto (em particular,
  NÃO MUST aplicar a janela automática de 2 horas definida na especificação
  original de controle de medicamentos).
- **FR-004**: Ocorrências cujo horário previsto ainda não chegou NÃO MUST
  aparecer na lista de doses.
- **FR-005**: O usuário MUST poder tomar, pular ou adiar (10, 30 ou 60
  minutos, sem limite de vezes) qualquer dose pendente visível na lista,
  esteja ela no horário, atrasada no mesmo dia ou de um dia anterior.
- **FR-006**: Tomar, pular ou adiar uma dose atrasada MUST ter os mesmos
  efeitos de domínio de uma dose no horário (histórico, estoque na tomada,
  contador de doses tomadas na tomada, novo horário no adiamento).
- **FR-007**: Cada item da lista MUST exibir data e horário previstos da
  ocorrência de forma que o usuário distinga doses de dias diferentes. A
  lista MUST estar ordenada pelo horário previsto vigente, das mais
  antigas para as mais recentes (mais atrasadas no topo).
- **FR-008**: Resolver uma dose (tomar ou pular) MUST tirá-la da lista de
  doses e NÃO MUST resolver automaticamente outras pendentes.
- **FR-009**: Doses já tomadas ou já puladas NÃO MUST reaparecer na lista
  de doses. Esta feature NÃO MUST reabrir ocorrências históricas
  automaticamente puladas no passado.
- **FR-010**: A lista MUST respeitar o escopo por usuário: cada pessoa vê
  apenas as próprias pendências.
- **FR-011**: A lista de doses com esse comportamento MUST estar disponível
  em Mobile e Web.
- **FR-012**: Se uma agenda ativa tiver um horário previsto já vencido e
  ainda sem ocorrência para aquele slot, o sistema MUST criar a ocorrência
  como pendente e exibi-la na lista. Isso MUST incluir horários de dias
  anteriores, não apenas o dia corrente. O sistema MUST NÃO duplicar um
  slot que já tenha ocorrência (pendente, tomada ou pulada), MUST NÃO
  criar slots anteriores à existência da agenda, e MUST NÃO completar
  slots do período em que a agenda não estava ativa.
- **FR-013**: O sistema MUST enviar lembrete no celular somente no
  instante em que a dose vence de fato (horário previsto vigente naquele
  momento, inclusive o novo horário após um adiamento). Completar horários
  atrasados que ainda não tinham ocorrência (FR-012) MUST NÃO disparar
  lembrete para essas ocorrências recém-criadas.

### Key Entities

- **Dose pendente**: ocorrência de tomada cujo horário previsto já chegou e
  que o usuário ainda não confirmou nem pulou. Permanece pendente
  independentemente de quantas horas ou dias se passaram.
- **Lista de doses**: tela em que o usuário vê e age sobre doses pendentes
  (tomar, pular, adiar).
- **Histórico de adesão**: registro de doses já tomadas ou puladas; só
  recebe a ocorrência depois da ação do usuário (ou de exclusão em cascata
  já existente). Não é o destino automático pelo relógio.
- **Agenda de tratamento**: continua definindo quando uma nova ocorrência
  pode surgir; não encerra sozinha as pendências já existentes só porque o
  dia passou.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Em 100% dos casos de teste com dose pendente sem ação do
  usuário, a ocorrência ainda está na lista 2 horas depois do horário
  previsto e também após a virada do dia.
- **SC-002**: Em 100% dos casos de teste, nenhuma dose pendente é marcada
  como pulada apenas pela passagem do tempo (0% de pulo automático por
  atraso).
- **SC-003**: Em 100% dos casos, uma dose cujo horário previsto ainda não
  chegou não aparece na lista.
- **SC-004**: Pelo menos 90% dos usuários de teste encontram e registram
  (tomar ou pular) uma dose atrasada — inclusive de um dia anterior — em
  menos de 30 segundos após abrir a lista, sem ajuda externa.
- **SC-005**: Em 100% das tomadas ou pulos de dose atrasada, o histórico
  reflete o resultado correto e a ocorrência some da lista na mesma
  consulta seguinte (até 3 segundos após a ação).
- **SC-006**: Em uma lista com pendências de datas diferentes, 100% dos
  itens de teste exibem data e horário que permitem distinguir o dia de
  cada ocorrência, e a ordem visível é das mais antigas para as mais
  recentes.
- **SC-007**: Em 100% dos casos de teste em que um horário vencido de
  agenda ativa não tem ocorrência, a pendência correspondente aparece na
  lista após o processamento, inclusive se o horário for de um dia
  anterior; 0% dos slots já tomados, pulados ou pendentes são duplicados.
- **SC-008**: Em 100% dos casos de teste de completar horários atrasados
  sem ocorrência, 0% dessas ocorrências recém-criadas geram lembrete no
  celular; o lembrete ocorre apenas quando a dose vence no horário.

## Assumptions

- Esta feature altera a regra da especificação original de controle de
  medicamentos em que, sem resposta ao lembrete, a dose pendente era marcada
  automaticamente como pulada após 2 horas (salvo adiamento com horário
  futuro). A partir desta feature, só a ação do usuário (tomar ou pular)
  encerra a pendência por atraso; exclusão de medicamento ou agenda
  continua podendo remover ocorrências, como já definido em specs
  anteriores.
- A dose continua a existir para a lista somente a partir do horário
  previsto: a lista não é um calendário das próximas tomadas futuras.
  Horários já vencidos sem ocorrência são completados como pendentes
  (FR-012); horários futuros continuam fora da lista.
- Lembrete no celular ocorre só no horário em que a dose vence de fato
  (incluindo o novo horário de um adiamento). Completar doses atrasadas
  que faltavam NÃO gera aviso; esta feature também não exige avisos
  periódicos enquanto a pendência permanece na lista.
- Ocorrências já gravadas no histórico como puladas (inclusive as puladas
  automaticamente no passado) não são revertidas para pendentes.
- Adiar continua disponível e não substitui tomar/pular: só desloca o
  horário vigente da mesma ocorrência pendente. Se o novo horário ainda é
  futuro, a dose some da lista até lá; se o novo horário já venceu, ela
  permanece visível.
- Idioma da interface: português (Brasil).
- Usuário autenticado e autorizado (Google + whitelist), como no restante
  do produto.
