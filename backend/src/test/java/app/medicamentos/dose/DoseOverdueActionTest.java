package app.medicamentos.dose;

import app.medicamentos.notify.DoseScheduler;
import app.medicamentos.support.ApiTestBase;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class DoseOverdueActionTest extends ApiTestBase {
    @Inject DoseScheduler scheduler;
    @Inject DoseTestHelper doses;

    @Test void takeAndSkipOverdueUpdateStockIndependently() {
        String email = "overdue-act@example.com";
        authorize(email);
        String med = medication(email, "Overdue", 20, 2);
        String schedule = schedule(email, med, "INDEFINITE", null);
        OffsetDateTime past = OffsetDateTime.now().minusHours(8).truncatedTo(ChronoUnit.MINUTES);
        UUID takeId = doses.seedDose(UUID.fromString(schedule), past, DoseStatus.PENDING);
        UUID skipId = doses.seedDose(UUID.fromString(schedule), past.plusMinutes(1), DoseStatus.PENDING);

        as(email).post(API + "/doses/" + takeId + "/take").then().statusCode(200).body("status", equalTo("TAKEN"));
        as(email).get(API + "/medications/" + med).then().statusCode(200).body("stockQuantity", equalTo(19));
        as(email).get(API + "/schedules/" + schedule).then().statusCode(200).body("takenCount", equalTo(1));

        as(email).post(API + "/doses/" + skipId + "/skip").then().statusCode(200).body("status", equalTo("SKIPPED"));
        as(email).get(API + "/medications/" + med).then().statusCode(200).body("stockQuantity", equalTo(19));
        as(email).get(API + "/doses?status=PENDING").then().statusCode(200)
                .body("id", not(hasItem(takeId.toString())))
                .body("id", not(hasItem(skipId.toString())));
    }

    @Test void snoozeHidesFutureButKeepsPastDueAndLeavesSibling() {
        String email = "overdue-snooze@example.com";
        authorize(email);
        String med = medication(email, "Snooze", 10, 2);
        String schedule = schedule(email, med, "INDEFINITE", null);
        scheduler.run();
        String dueId = pendingId(email, schedule);
        OffsetDateTime veryPast = OffsetDateTime.now().minusHours(4).truncatedTo(ChronoUnit.MINUTES);
        UUID sibling = doses.seedDose(UUID.fromString(schedule), veryPast, DoseStatus.PENDING);
        UUID stillPast = doses.seedDose(UUID.fromString(schedule), veryPast.minusHours(2), DoseStatus.PENDING);

        as(email).body(Map.of("minutes", 10)).post(API + "/doses/" + dueId + "/snooze").then().statusCode(200);
        as(email).get(API + "/doses?status=PENDING").then().statusCode(200)
                .body("id", not(hasItem(dueId)))
                .body("id", hasItem(sibling.toString()));
        as(email).post(API + "/doses/" + dueId + "/skip").then().statusCode(200);

        as(email).body(Map.of("minutes", 10)).post(API + "/doses/" + stillPast + "/snooze").then().statusCode(200);
        as(email).get(API + "/doses?status=PENDING").then().statusCode(200)
                .body("id", hasItem(stillPast.toString()))
                .body("id", hasItem(sibling.toString()));

        as(email).post(API + "/doses/" + sibling + "/skip").then().statusCode(200);
        as(email).get(API + "/doses?status=PENDING").then().statusCode(200)
                .body("id", hasItem(stillPast.toString()))
                .body("id", not(hasItem(sibling.toString())));
    }

    private String pendingId(String email, String scheduleId) {
        return as(email).get(API + "/doses?status=PENDING").then().statusCode(200).extract().jsonPath()
                .getString("find { it.scheduleId == '" + scheduleId + "' }.id");
    }
}
