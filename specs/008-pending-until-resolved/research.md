# Research: Doses Pendentes até Confirmação ou Pulo

**Feature**: `008-pending-until-resolved` | **Date**: 2026-09-02

## 1. Remover pulo automático de 2 horas

**Decision**: Apagar o bloco do `DoseScheduler` que marca `PENDING` como
`SKIPPED` quando `scheduledAt < now - 2h`. Só o usuário (tomar/pular) ou
cascata 004/006 encerram a pendência.

**Rationale**: FR-003 / SC-002. A janela de 001 deixa a lista vazia e impede
registrar a tomada.

**Alternatives considered**: Alongar a janela (24h/7d) — ainda some sozinha e
contradiz “mesmo que o dia passe”; flag `auto_skip_hours=0` — overkill para
uma regra agora binária.

## 2. Catch-up de horários vencidos sem ocorrência

**Decision**: A cada minuto, para cada agenda `ACTIVE`, gerar `PENDING` para
todo slot `(dia da semana + horário)` com
`last_activated_at ≤ target ≤ now` (minuto truncado, fuso `APP_TIMEZONE`)
e `count(scheduleId, originalScheduledAt = target) == 0`. Não enviar push
para esses inserts. O slot do minuto corrente entra no mesmo loop;
o push continua só para `PENDING` com `scheduledAt` no minuto atual.

**Rationale**: FR-012 / clarificação 2026-09-02 (completar lacunas, inclusive
dias anteriores, sem notificar). Unicidade por `originalScheduledAt` evita
duplicar TAKEN/SKIPPED/PENDING e não reabre histórico.

**Alternatives considered**: Só o minuto exato (status quo — rejeitado);
catch-up só do dia corrente (rejeitado na clarify); criar no `GET /doses`
(lazy — esconde falha se ninguém abrir a lista e complica transação).

## 3. Cursor `last_activated_at` (não preencher pausa)

**Decision**: Coluna `treatment_schedules.last_activated_at` (timestamptz,
NOT NULL). V8 backfill = `created_at`.

Atualizar para `now` quando:

- a agenda é criada (`ACTIVE`);
- o status passa a `ACTIVE` (reativar pausada/cancelada/concluída);
- a recorrência (dias ou horários) muda (junto com a purga de PENDING da 006).

Não atualizar ao pausar, concluir por N tomadas, nem em PATCH só de
quantidade/duração.

Catch-up ignora agendas que não estão `ACTIVE` e não gera `target` anterior
a `last_activated_at`.

**Rationale**: FR-012 exige não completar período inativo. Não há histórico
de status; o cursor é o mínimo que preserva o buraco da pausa e alinha a
006 (“próximo slot” após mudar horários).

**Alternatives considered**: Catch-up desde `created_at` sempre (preencheria
pausa); tabela de histórico de status (overkill); usar só `updated_at`
(muda em PATCH irrelevante).

## 4. Lista PENDING: só devidas, mais antigas primeiro

**Decision**: `GET /doses?status=PENDING` retorna apenas `scheduledAt <= now`
e ordena `scheduledAt ASC`. `GET /doses` sem `status=PENDING` (histórico)
mantém ordem `scheduledAt DESC`. Take/skip/snooze por id inalterados (dose
adiada futura continua acionável por id, só não aparece na lista).

**Rationale**: FR-001 / FR-007 / clarificações de adiamento e ordem. Histórico
continua “mais recente no topo”.

**Alternatives considered**: Filtrar só no Angular (API mentiria pendentes
futuras); query `due=true` nova (desnecessária se PENDING da tela já é
“devidas”); inverter também o histórico (piora 007).

## 5. Push

**Decision**: Manter envio no minuto em que `scheduledAt` vigente cai
(inclui reaparecimento após snooze). Catch-up e persistência de atraso **não**
chamam `WebPushService`. Sem lembretes periódicos enquanto a dose permanece
na lista.

**Rationale**: FR-013 / clarificação 2026-09-02. `NotificationLog` já evita
reenvio no mesmo `scheduledAt`+device.

**Alternatives considered**: Push em cada backfill (spam); digest diário
(fora do escopo).

## 6. Schema / UI

**Decision**: Uma migração V8. Sem novos endpoints. UI `/doses`: manter
`dd/MM/yyyy HH:mm` (já distingue o dia); copy da página alinhada a pendências
atrasadas; ordem vem da API.

**Rationale**: Data já atende US3; FR-011 Mobile+Web na mesma rota.

**Alternatives considered**: Badge “Atrasada” (não pedido; data+ordem
bastam); expor `lastActivatedAt` na API de agendas (interno).
