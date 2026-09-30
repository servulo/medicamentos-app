package app.medicamentos.dose;

import app.medicamentos.notify.NotificationLogEntity;
import app.medicamentos.schedule.TreatmentScheduleEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.OffsetDateTime;
import java.util.UUID;

@ApplicationScoped
public class DoseTestHelper {
    @Transactional
    public void setLastActivatedAt(UUID scheduleId, OffsetDateTime at) {
        TreatmentScheduleEntity s = TreatmentScheduleEntity.findById(scheduleId);
        s.lastActivatedAt = at;
    }

    @Transactional
    public void setDaysAndTimes(UUID scheduleId, String daysOfWeek, String timesOfDay) {
        TreatmentScheduleEntity s = TreatmentScheduleEntity.findById(scheduleId);
        s.daysOfWeek = daysOfWeek;
        s.timesOfDay = timesOfDay;
    }

    @Transactional
    public UUID seedDose(UUID scheduleId, OffsetDateTime scheduledAt, DoseStatus status) {
        TreatmentScheduleEntity s = TreatmentScheduleEntity.findById(scheduleId);
        DoseOccurrenceEntity d = new DoseOccurrenceEntity();
        d.id = UUID.randomUUID();
        d.scheduleId = s.id;
        d.userId = s.userId;
        d.medicationId = s.medicationId;
        d.scheduledAt = scheduledAt;
        d.originalScheduledAt = scheduledAt;
        d.status = status;
        d.snoozeCount = 0;
        d.createdAt = OffsetDateTime.now();
        if (status != DoseStatus.PENDING) d.resolvedAt = OffsetDateTime.now();
        d.persist();
        return d.id;
    }

    @Transactional
    public void backdate(UUID doseId, OffsetDateTime scheduledAt) {
        DoseOccurrenceEntity d = DoseOccurrenceEntity.findById(doseId);
        d.scheduledAt = scheduledAt;
        d.originalScheduledAt = scheduledAt;
    }

    @Transactional
    public long logsFor(UUID doseId) {
        return NotificationLogEntity.count("doseId", doseId);
    }

    @Transactional
    public long occurrenceCount(UUID scheduleId) {
        return DoseOccurrenceEntity.count("scheduleId", scheduleId);
    }
}
