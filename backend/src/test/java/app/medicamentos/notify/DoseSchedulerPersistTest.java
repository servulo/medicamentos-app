package app.medicamentos.notify;

import app.medicamentos.dose.DoseStatus;
import app.medicamentos.dose.DoseTestHelper;
import app.medicamentos.support.ApiTestBase;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class DoseSchedulerPersistTest extends ApiTestBase {
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    @Inject DoseScheduler scheduler;
    @Inject DoseTestHelper doses;

    @Test void overduePendingIsNotAutoSkipped() {
        String email = "persist-noskip@example.com";
        authorize(email);
        String med = medication(email, "NoSkip", 10, 2);
        String schedule = schedule(email, med, "INDEFINITE", null);
        scheduler.run();
        String id = pendingId(email, schedule);
        OffsetDateTime past = OffsetDateTime.now().minusHours(3).truncatedTo(ChronoUnit.MINUTES);
        doses.backdate(UUID.fromString(id), past);
        scheduler.run();
        as(email).get(API + "/doses?status=PENDING").then().statusCode(200).body("id", hasItem(id));
        as(email).get(API + "/doses?status=SKIPPED").then().statusCode(200).body("id", not(hasItem(id)));
    }

    @Test void catchUpCreatesDueSlotWithoutPushOrDuplicate() {
        String email = "persist-catchup@example.com";
        authorize(email);
        String med = medication(email, "CatchUp", 10, 2);
        String schedule = schedule(email, med, "INDEFINITE", null);
        UUID scheduleId = UUID.fromString(schedule);
        ZonedDateTime now = ZonedDateTime.now(ZONE);
        ZonedDateTime past = now.minusHours(2).truncatedTo(ChronoUnit.MINUTES);
        doses.setDaysAndTimes(scheduleId, "1,2,3,4,5,6,7", past.toLocalTime().toString());
        doses.setLastActivatedAt(scheduleId, now.minusHours(6).toOffsetDateTime());
        scheduler.run();
        String id = pendingId(email, schedule);
        assertThat(doses.logsFor(UUID.fromString(id)), equalTo(0L));
        long afterFirst = doses.occurrenceCount(scheduleId);
        scheduler.run();
        assertThat(doses.occurrenceCount(scheduleId), equalTo(afterFirst));

        String takenSchedule = schedule(email, med, "INDEFINITE", null);
        UUID takenId = UUID.fromString(takenSchedule);
        doses.setDaysAndTimes(takenId, "1,2,3,4,5,6,7", past.toLocalTime().toString());
        doses.setLastActivatedAt(takenId, now.minusHours(6).toOffsetDateTime());
        doses.seedDose(takenId, past.toOffsetDateTime(), DoseStatus.TAKEN);
        scheduler.run();
        assertThat(doses.occurrenceCount(takenId), equalTo(1L));
    }

    @Test void catchUpSkipsPausedGapAndSlotsBeforeCursor() {
        String email = "persist-pause@example.com";
        authorize(email);
        String med = medication(email, "PauseGap", 10, 2);
        String schedule = schedule(email, med, "INDEFINITE", null);
        UUID scheduleId = UUID.fromString(schedule);
        ZonedDateTime now = ZonedDateTime.now(ZONE);
        ZonedDateTime past = now.minusHours(2).truncatedTo(ChronoUnit.MINUTES);
        doses.setDaysAndTimes(scheduleId, "1,2,3,4,5,6,7", past.toLocalTime().toString());
        doses.setLastActivatedAt(scheduleId, now.toOffsetDateTime());
        scheduler.run();
        as(email).get(API + "/doses?status=PENDING").then().statusCode(200)
                .body("find { it.scheduleId == '" + schedule + "' }", nullValue());

        as(email).body(java.util.Map.of("status", "PAUSED")).patch(API + "/schedules/" + schedule).then().statusCode(200);
        as(email).body(java.util.Map.of("status", "ACTIVE")).patch(API + "/schedules/" + schedule).then().statusCode(200);
        scheduler.run();
        as(email).get(API + "/doses?status=PENDING").then().statusCode(200)
                .body("find { it.scheduleId == '" + schedule + "' }", nullValue());
    }

    private String pendingId(String email, String scheduleId) {
        return as(email).get(API + "/doses?status=PENDING").then().statusCode(200).extract().jsonPath()
                .getString("find { it.scheduleId == '" + scheduleId + "' }.id");
    }
}
