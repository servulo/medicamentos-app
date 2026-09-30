package app.medicamentos.notify;

import app.medicamentos.dose.*;
import app.medicamentos.schedule.*;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@ApplicationScoped
public class DoseScheduler {
    @ConfigProperty(name = "app.timezone") String timezone;
    @Inject WebPushService push;

    @Scheduled(cron = "0 * * * * ?")
    @Transactional
    public void run() {
        ZoneId zone = ZoneId.of(timezone);
        ZonedDateTime now = ZonedDateTime.now(zone);
        OffsetDateTime instantNow = now.toOffsetDateTime();
        OffsetDateTime nowMinute = instantNow.truncatedTo(ChronoUnit.MINUTES);

        for (TreatmentScheduleEntity schedule : TreatmentScheduleEntity.<TreatmentScheduleEntity>list("status", ScheduleStatus.ACTIVE)) {
            OffsetDateTime from = schedule.lastActivatedAt.truncatedTo(ChronoUnit.MINUTES);
            LocalDate fromDate = from.atZoneSameInstant(zone).toLocalDate();
            LocalDate toDate = now.toLocalDate();
            Set<Instant> existing = DoseOccurrenceEntity.<DoseOccurrenceEntity>list("scheduleId", schedule.id)
                    .stream()
                    .map(d -> d.originalScheduledAt.toInstant())
                    .collect(Collectors.toSet());
            for (LocalDate date = fromDate; !date.isAfter(toDate); date = date.plusDays(1)) {
                if (!ScheduleService.days(schedule).contains(date.getDayOfWeek().getValue())) continue;
                for (String rawTime : ScheduleService.times(schedule)) {
                    LocalTime time = LocalTime.parse(rawTime);
                    OffsetDateTime target = ZonedDateTime.of(date, time, zone).toOffsetDateTime()
                            .truncatedTo(ChronoUnit.MINUTES);
                    if (target.isBefore(from) || target.isAfter(nowMinute)) continue;
                    if (!existing.add(target.toInstant())) continue;
                    DoseOccurrenceEntity dose = new DoseOccurrenceEntity();
                    dose.id = UUID.randomUUID();
                    dose.scheduleId = schedule.id;
                    dose.userId = schedule.userId;
                    dose.medicationId = schedule.medicationId;
                    dose.scheduledAt = target;
                    dose.originalScheduledAt = target;
                    dose.status = DoseStatus.PENDING;
                    dose.snoozeCount = 0;
                    dose.createdAt = instantNow;
                    dose.persist();
                }
            }
        }

        List<DoseOccurrenceEntity> due = DoseOccurrenceEntity.list(
                "status = ?1 and scheduledAt >= ?2 and scheduledAt < ?3",
                DoseStatus.PENDING, nowMinute, nowMinute.plusMinutes(1));
        due.forEach(push::send);
    }
}
