package app.medicamentos.dose;

import app.medicamentos.notify.DoseScheduler;
import app.medicamentos.support.ApiTestBase;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class DosePendingListTest extends ApiTestBase {
    @Inject DoseScheduler scheduler;
    @Inject DoseTestHelper doses;

    @Test void listsDuePendingAndHidesFutureAndOtherUsers() {
        String email = "pending-list@example.com";
        String other = "pending-list-other@example.com";
        authorize(email);
        authorize(other);
        String med = medication(email, "ListDue", 10, 2);
        String schedule = schedule(email, med, "INDEFINITE", null);
        scheduler.run();
        String dueId = pendingId(email, schedule);

        OffsetDateTime future = OffsetDateTime.now().plusMinutes(45).truncatedTo(ChronoUnit.MINUTES);
        UUID futureId = doses.seedDose(UUID.fromString(schedule), future, DoseStatus.PENDING);

        OffsetDateTime past = OffsetDateTime.now().minusHours(5).truncatedTo(ChronoUnit.MINUTES);
        UUID pastId = doses.seedDose(UUID.fromString(schedule), past, DoseStatus.PENDING);

        String otherMed = medication(other, "Other", 10, 2);
        String otherSchedule = schedule(other, otherMed, "INDEFINITE", null);
        scheduler.run();
        String otherPending = pendingId(other, otherSchedule);

        as(email).get(API + "/doses?status=PENDING").then().statusCode(200)
                .body("id", hasItems(dueId, pastId.toString()))
                .body("id", not(hasItem(futureId.toString())))
                .body("id", not(hasItem(otherPending)));
    }

    private String pendingId(String email, String scheduleId) {
        return as(email).get(API + "/doses?status=PENDING").then().statusCode(200).extract().jsonPath()
                .getString("find { it.scheduleId == '" + scheduleId + "' }.id");
    }
}
