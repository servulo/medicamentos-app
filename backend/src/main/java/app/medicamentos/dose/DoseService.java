package app.medicamentos.dose;

import app.medicamentos.auth.CurrentUser;
import app.medicamentos.medication.*;
import app.medicamentos.notify.NotificationLogEntity;
import app.medicamentos.schedule.*;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Stream;

@ApplicationScoped
public class DoseService {
    @Inject CurrentUser user;
    @Inject MedicationService medications;

    public List<DoseOccurrenceEntity> list(UUID medicationId, DoseStatus status, OffsetDateTime from, OffsetDateTime to) {
        OffsetDateTime now = OffsetDateTime.now();
        Stream<DoseOccurrenceEntity> stream = DoseOccurrenceEntity
                .<DoseOccurrenceEntity>list("userId = ?1", user.id()).stream()
                .filter(d -> medicationId == null || d.medicationId.equals(medicationId))
                .filter(d -> status == null || d.status == status)
                .filter(d -> from == null || !d.scheduledAt.isBefore(from))
                .filter(d -> to == null || !d.scheduledAt.isAfter(to));
        if (status == DoseStatus.PENDING) {
            return stream
                    .filter(d -> !d.scheduledAt.isAfter(now))
                    .sorted(Comparator.comparing(d -> d.scheduledAt))
                    .toList();
        }
        return stream.sorted(Comparator.comparing((DoseOccurrenceEntity d) -> d.scheduledAt).reversed()).toList();
    }

    @Transactional
    public DoseOccurrenceEntity take(UUID id) {
        DoseOccurrenceEntity dose = pendingLocked(id);
        dose.status = DoseStatus.TAKEN;
        dose.resolvedAt = OffsetDateTime.now();
        TreatmentScheduleEntity schedule = TreatmentScheduleEntity.findById(dose.scheduleId);
        schedule.takenCount++;
        schedule.updatedAt = OffsetDateTime.now();
        if (schedule.durationType == DurationType.FIXED_TAKEN_DOSES
                && schedule.takenCount >= schedule.maxTakenDoses)
            schedule.status = ScheduleStatus.COMPLETED;
        medications.decrementStock(MedicationEntity.findById(dose.medicationId), schedule.quantityPerDose);
        return dose;
    }

    @Transactional
    public DoseOccurrenceEntity skip(UUID id) {
        DoseOccurrenceEntity dose = pendingLocked(id);
        dose.status = DoseStatus.SKIPPED;
        dose.resolvedAt = OffsetDateTime.now();
        return dose;
    }

    @Transactional
    public DoseOccurrenceEntity snooze(UUID id, int minutes) {
        if (minutes != 10 && minutes != 30 && minutes != 60)
            throw MedicationService.error(400, "minutes must be 10, 30 or 60");
        DoseOccurrenceEntity dose = pendingLocked(id);
        dose.scheduledAt = dose.scheduledAt.plusMinutes(minutes);
        dose.snoozeCount++;
        return dose;
    }

    @Transactional
    public void deleteOne(UUID id) {
        DoseOccurrenceEntity dose = DoseOccurrenceEntity.find("id = ?1 and userId = ?2", id, user.id())
                .withLock(LockModeType.PESSIMISTIC_WRITE).firstResult();
        if (dose == null) throw MedicationService.error(404, "Dose not found");
        if (dose.status == DoseStatus.PENDING)
            throw MedicationService.error(409, "Pending doses cannot be deleted from history");
        purgeNotificationLogs(List.of(dose.id));
        dose.delete();
    }

    @Transactional
    public void clearHistory(UUID medicationId) {
        List<DoseOccurrenceEntity> doses = DoseOccurrenceEntity
                .<DoseOccurrenceEntity>list("userId = ?1", user.id()).stream()
                .filter(d -> d.status == DoseStatus.TAKEN || d.status == DoseStatus.SKIPPED)
                .filter(d -> medicationId == null || d.medicationId.equals(medicationId))
                .toList();
        if (doses.isEmpty()) return;
        purgeNotificationLogs(doses.stream().map(d -> d.id).toList());
        for (DoseOccurrenceEntity dose : doses) {
            dose.delete();
        }
    }

    private void purgeNotificationLogs(Collection<UUID> doseIds) {
        for (UUID doseId : doseIds) {
            NotificationLogEntity.delete("doseId = ?1", doseId);
        }
    }

    private DoseOccurrenceEntity pendingLocked(UUID id) {
        DoseOccurrenceEntity dose = DoseOccurrenceEntity.find("id = ?1 and userId = ?2", id, user.id())
                .withLock(LockModeType.PESSIMISTIC_WRITE).firstResult();
        if (dose == null) throw MedicationService.error(404, "Dose not found");
        if (dose.status != DoseStatus.PENDING) throw MedicationService.error(409, "Dose is already resolved");
        return dose;
    }
}
