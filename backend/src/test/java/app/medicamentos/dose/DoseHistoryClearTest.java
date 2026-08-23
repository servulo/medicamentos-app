package app.medicamentos.dose;

import app.medicamentos.notify.DoseScheduler;
import app.medicamentos.support.ApiTestBase;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class DoseHistoryClearTest extends ApiTestBase {
    @Inject DoseScheduler scheduler;

    @Test void clearByMedicationRemovesOnlyThatHistory() {
        String email = "hist-clear-med@example.com";
        authorize(email);
        String medA = medication(email, "Clear A", 20, 5);
        String medB = medication(email, "Clear B", 20, 5);
        String schedA = schedule(email, medA, "INDEFINITE", null, 1);
        String schedB = schedule(email, medB, "INDEFINITE", null, 1);

        scheduler.run();
        String doseA = pendingDose(email, schedA);
        as(email).post(API + "/doses/" + doseA + "/take").then().statusCode(200);
        scheduler.run();
        String doseB = pendingDose(email, schedB);
        as(email).post(API + "/doses/" + doseB + "/skip").then().statusCode(200);

        int stockA = as(email).get(API + "/medications/" + medA).then().statusCode(200).extract().path("stockQuantity");
        int takenA = as(email).get(API + "/schedules/" + schedA).then().statusCode(200).extract().path("takenCount");

        as(email).delete(API + "/doses?medicationId=" + medA).then().statusCode(204);
        as(email).get(API + "/doses?medicationId=" + medA).then().statusCode(200)
                .body("findAll { it.status == 'TAKEN' || it.status == 'SKIPPED' }", hasSize(0));
        as(email).get(API + "/doses?status=SKIPPED&medicationId=" + medB).then().statusCode(200)
                .body("id", hasItem(doseB));
        as(email).get(API + "/medications/" + medA).then().statusCode(200).body("stockQuantity", equalTo(stockA));
        as(email).get(API + "/schedules/" + schedA).then().statusCode(200).body("takenCount", equalTo(takenA));
    }

    @Test void clearAllRemovesTakenAndSkippedButKeepsPending() {
        String email = "hist-clear-all@example.com";
        authorize(email);
        String med = medication(email, "Clear All", 30, 5);
        String schedTaken = schedule(email, med, "INDEFINITE", null, 1);
        String schedSkipped = schedule(email, med, "INDEFINITE", null, 1);
        String schedPending = schedule(email, med, "INDEFINITE", null, 1);

        scheduler.run();
        String takenId = pendingDose(email, schedTaken);
        as(email).post(API + "/doses/" + takenId + "/take").then().statusCode(200);
        String skippedId = pendingDose(email, schedSkipped);
        as(email).post(API + "/doses/" + skippedId + "/skip").then().statusCode(200);
        String pendingId = pendingDose(email, schedPending);

        int stock = as(email).get(API + "/medications/" + med).then().statusCode(200).extract().path("stockQuantity");
        int takenCount = as(email).get(API + "/schedules/" + schedTaken).then().statusCode(200).extract().path("takenCount");

        as(email).delete(API + "/doses").then().statusCode(204);
        as(email).get(API + "/doses?status=TAKEN&medicationId=" + med).then().statusCode(200).body("", hasSize(0));
        as(email).get(API + "/doses?status=SKIPPED&medicationId=" + med).then().statusCode(200).body("", hasSize(0));
        as(email).get(API + "/doses?status=PENDING").then().statusCode(200).body("id", hasItem(pendingId));
        as(email).get(API + "/medications/" + med).then().statusCode(200).body("stockQuantity", equalTo(stock));
        as(email).get(API + "/schedules/" + schedTaken).then().statusCode(200).body("takenCount", equalTo(takenCount));
    }

    @Test void clearWithNoMatchingRowsReturns204() {
        String email = "hist-clear-empty@example.com";
        authorize(email);
        String med = medication(email, "Clear Empty", 10, 2);
        as(email).delete(API + "/doses?medicationId=" + med).then().statusCode(204);
        as(email).delete(API + "/doses").then().statusCode(204);
    }

    @Test void clearDoesNotAffectOtherUserHistory() {
        String owner = "hist-clear-owner@example.com";
        String other = "hist-clear-other@example.com";
        authorize(owner);
        authorize(other);
        String medOwner = medication(owner, "Owner Clear", 10, 2);
        String medOther = medication(other, "Other Clear", 10, 2);
        String schedOwner = schedule(owner, medOwner, "INDEFINITE", null);
        String schedOther = schedule(other, medOther, "INDEFINITE", null);
        scheduler.run();
        String doseOwner = pendingDose(owner, schedOwner);
        as(owner).post(API + "/doses/" + doseOwner + "/skip").then().statusCode(200);
        String doseOther = pendingDose(other, schedOther);
        as(other).post(API + "/doses/" + doseOther + "/skip").then().statusCode(200);

        as(owner).delete(API + "/doses").then().statusCode(204);
        as(other).get(API + "/doses?status=SKIPPED&medicationId=" + medOther).then().statusCode(200)
                .body("id", hasItem(doseOther));
    }

    private String pendingDose(String email, String scheduleId) {
        return as(email).get(API + "/doses?status=PENDING").then().statusCode(200).extract().jsonPath()
                .getString("find { it.scheduleId == '" + scheduleId + "' }.id");
    }
}
