package app.medicamentos.dose;

import app.medicamentos.support.ApiTestBase;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class DosePendingOrderTest extends ApiTestBase {
    @Inject DoseTestHelper doses;

    @Test void pendingOldestFirstHistoryNewestFirst() {
        String email = "pending-order@example.com";
        authorize(email);
        String med = medication(email, "Order", 10, 2);
        String schedule = schedule(email, med, "INDEFINITE", null);
        OffsetDateTime older = OffsetDateTime.now().minusDays(1).truncatedTo(ChronoUnit.MINUTES);
        OffsetDateTime newer = OffsetDateTime.now().minusHours(1).truncatedTo(ChronoUnit.MINUTES);
        UUID olderPending = doses.seedDose(UUID.fromString(schedule), older, DoseStatus.PENDING);
        UUID newerPending = doses.seedDose(UUID.fromString(schedule), newer, DoseStatus.PENDING);

        List<String> pendingIds = as(email).get(API + "/doses?status=PENDING").then().statusCode(200)
                .extract().jsonPath().getList("id");
        org.junit.jupiter.api.Assertions.assertEquals(olderPending.toString(), pendingIds.get(0));
        org.junit.jupiter.api.Assertions.assertTrue(pendingIds.indexOf(olderPending.toString())
                < pendingIds.indexOf(newerPending.toString()));

        UUID olderTaken = doses.seedDose(UUID.fromString(schedule), older.minusDays(1), DoseStatus.TAKEN);
        UUID newerTaken = doses.seedDose(UUID.fromString(schedule), newer.minusMinutes(10), DoseStatus.TAKEN);
        List<String> takenIds = as(email).get(API + "/doses?status=TAKEN").then().statusCode(200)
                .extract().jsonPath().getList("id");
        org.junit.jupiter.api.Assertions.assertTrue(takenIds.indexOf(newerTaken.toString())
                < takenIds.indexOf(olderTaken.toString()));
    }
}
