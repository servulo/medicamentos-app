package app.medicamentos.dose;

import app.medicamentos.notify.DoseScheduler;
import app.medicamentos.support.ApiTestBase;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class DoseHistoryDeleteTest extends ApiTestBase {
    @Inject DoseScheduler scheduler;

    @Test void deleteTakenRemovesRecordWithoutChangingStockOrTakenCount() {
        String email = "hist-del-taken@example.com";
        authorize(email);
        String med = medication(email, "Hist Del Taken", 20, 10);
        String scheduleId = schedule(email, med, "INDEFINITE", null, 1);
        scheduler.run();
        String doseId = pendingDose(email, scheduleId);
        as(email).post(API + "/doses/" + doseId + "/take").then().statusCode(200);

        int stockBefore = as(email).get(API + "/medications/" + med).then().statusCode(200).extract().path("stockQuantity");
        int takenBefore = as(email).get(API + "/schedules/" + scheduleId).then().statusCode(200).extract().path("takenCount");

        as(email).delete(API + "/doses/" + doseId).then().statusCode(204);
        as(email).get(API + "/doses?medicationId=" + med).then().statusCode(200).body("id", not(hasItem(doseId)));
        as(email).get(API + "/medications/" + med).then().statusCode(200).body("stockQuantity", equalTo(stockBefore));
        as(email).get(API + "/schedules/" + scheduleId).then().statusCode(200)
                .body("takenCount", equalTo(takenBefore));
        as(email).delete(API + "/doses/" + doseId).then().statusCode(404);
    }

    @Test void deleteSkippedRemovesRecordWithoutChangingStockOrTakenCount() {
        String email = "hist-del-skip@example.com";
        authorize(email);
        String med = medication(email, "Hist Del Skip", 15, 5);
        String scheduleId = schedule(email, med, "INDEFINITE", null, 1);
        scheduler.run();
        String doseId = pendingDose(email, scheduleId);
        as(email).post(API + "/doses/" + doseId + "/skip").then().statusCode(200);

        int stockBefore = as(email).get(API + "/medications/" + med).then().statusCode(200).extract().path("stockQuantity");
        int takenBefore = as(email).get(API + "/schedules/" + scheduleId).then().statusCode(200).extract().path("takenCount");

        as(email).delete(API + "/doses/" + doseId).then().statusCode(204);
        as(email).get(API + "/doses?status=SKIPPED&medicationId=" + med).then().statusCode(200)
                .body("id", not(hasItem(doseId)));
        as(email).get(API + "/medications/" + med).then().statusCode(200).body("stockQuantity", equalTo(stockBefore));
        as(email).get(API + "/schedules/" + scheduleId).then().statusCode(200)
                .body("takenCount", equalTo(takenBefore));
    }

    @Test void deletePendingReturns409() {
        String email = "hist-del-pending@example.com";
        authorize(email);
        String med = medication(email, "Hist Del Pending", 10, 2);
        String scheduleId = schedule(email, med, "INDEFINITE", null);
        scheduler.run();
        String doseId = pendingDose(email, scheduleId);

        as(email).delete(API + "/doses/" + doseId).then().statusCode(409);
        as(email).get(API + "/doses?status=PENDING").then().statusCode(200).body("id", hasItem(doseId));
    }

    @Test void otherUserCannotDeleteDose() {
        String owner = "hist-del-owner@example.com";
        String other = "hist-del-other@example.com";
        authorize(owner);
        authorize(other);
        String med = medication(owner, "Owner Dose", 10, 2);
        String scheduleId = schedule(owner, med, "INDEFINITE", null);
        scheduler.run();
        String doseId = pendingDose(owner, scheduleId);
        as(owner).post(API + "/doses/" + doseId + "/skip").then().statusCode(200);

        as(other).delete(API + "/doses/" + doseId).then().statusCode(404);
        as(owner).get(API + "/doses?status=SKIPPED&medicationId=" + med).then().statusCode(200)
                .body("id", hasItem(doseId));
        as(owner).get(API + "/medications/" + med).then().statusCode(200);
        as(owner).get(API + "/schedules/" + scheduleId).then().statusCode(200);
    }

    private String pendingDose(String email, String scheduleId) {
        return as(email).get(API + "/doses?status=PENDING").then().statusCode(200).extract().jsonPath()
                .getString("find { it.scheduleId == '" + scheduleId + "' }.id");
    }
}
