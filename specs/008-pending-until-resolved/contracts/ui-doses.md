# UI Contract: Lista de Doses Pendentes

**Feature**: `008-pending-until-resolved` | **Date**: 2026-09-02  
**Route**: `/doses` (`DosesPage`)  
**HTTP**: `GET /api/doses?status=PENDING`; `POST .../take|skip|snooze`

## Layout (delta)

Manter o cartão por dose (nome, data/hora, adiamentos, Tomar / Pular /
Adiar). Ajustes:

| Elemento | Comportamento |
|----------|----------------|
| Subtítulo da página | Deixar claro que a lista inclui doses **já no horário ou atrasadas**, até Tomar ou Pular — não “só as próximas do relógio” |
| Data/hora | Continuar `dd/MM/yyyy HH:mm` (obrigatório para distinguir o dia) |
| Ordem | A que a API devolver (mais antigas no topo). Sem reordenar no cliente |
| Ações | Tomar, Pular, Adiar 10/30/60 — iguais para atraso e horário |
| Vazio | “Nenhuma dose pendente.” quando a API retornar `[]` |
| Ativar notificações | Inalterado |

Não é obrigatório badge “Atrasada”: a data e a posição no topo bastam.

## Fluxos

| Ação | Resultado na UI |
|------|-----------------|
| Abrir `/doses` | `GET PENDING`; cartões do mais antigo ao mais novo |
| Tomar / Pular | POST; recarregar; item some; histórico recebe o registro |
| Adiar para horário futuro | POST snooze; recarregar; item some até o novo horário |
| Adiar ainda no passado (atraso grande + 10 min) | Item permanece, com o novo horário |

## Estados

| Estado | UI |
|--------|-----|
| Várias datas | Cada linha mostra o dia correto; mais atrasada no topo |
| Só atrasadas | Lista não vazia; ações habilitadas |
| Após virada do dia sem ação | Itens de ontem continuam até Tomar/Pular |
| Erro de API | Padrão do app (`alert` / interceptor); sem E2E gate |

## Fora de escopo UI

- Calendário de doses futuras (ainda não vencidas).
- Lembrete extra na tela para atraso.
- Reabrir itens do Histórico.
- Expor cursor de ativação da agenda.
