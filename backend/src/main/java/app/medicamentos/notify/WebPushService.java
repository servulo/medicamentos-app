package app.medicamentos.notify;

import app.medicamentos.device.PushDeviceEntity;
import app.medicamentos.dose.DoseOccurrenceEntity;
import app.medicamentos.medication.MedicationEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Subscription;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import java.security.Security;
import java.time.OffsetDateTime;
import java.util.*;

@ApplicationScoped
public class WebPushService {
    @ConfigProperty(name = "app.vapid.public-key", defaultValue = "") String publicKey;
    @ConfigProperty(name = "app.vapid.private-key", defaultValue = "") String privateKey;
    @ConfigProperty(name = "app.vapid.subject") String subject;
    private volatile PushService pushService;
    private final ObjectMapper json = new ObjectMapper();

    @Transactional
    public void send(DoseOccurrenceEntity dose) {
        List<PushDeviceEntity> devices = PushDeviceEntity.list("userId = ?1 and isMobile = true", dose.userId);
        for (PushDeviceEntity device : devices) {
            if (device.unusable()) {
                remove(device);
                continue;
            }
            if (NotificationLogEntity.count("doseId = ?1 and deviceId = ?2 and scheduledAt = ?3",
                    dose.id, device.id, dose.scheduledAt) > 0) continue;
            NotificationLogEntity log = new NotificationLogEntity();
            log.id = UUID.randomUUID();
            log.doseId = dose.id;
            log.deviceId = device.id;
            log.scheduledAt = dose.scheduledAt;
            log.sentAt = OffsetDateTime.now();
            boolean dropDevice = false;
            try {
                if (!configured()) throw new IllegalStateException("VAPID keys are not configured");
                Subscription subscription = new Subscription(device.endpoint,
                        new Subscription.Keys(device.p256dh, device.auth));
                int status = service().send(new Notification(subscription, payload(dose))).getStatusLine().getStatusCode();
                log.success = status >= 200 && status < 300;
                if (status == 404 || status == 410) dropDevice = true;
                if (!log.success) log.errorDetail = "Push provider returned HTTP " + status;
            } catch (Exception e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                log.success = false;
                log.errorDetail = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
            if (dropDevice) {
                Log.warnf("Push subscription gone for dose %s/device %s: %s", dose.id, device.id, log.errorDetail);
                remove(device);
                continue;
            }
            log.persist();
            if (!log.success) Log.warnf("Push failed for dose %s/device %s: %s", dose.id, device.id, log.errorDetail);
        }
    }

    private String payload(DoseOccurrenceEntity dose) throws Exception {
        String name = "Está na hora da sua dose.";
        MedicationEntity medication = MedicationEntity.findById(dose.medicationId);
        if (medication != null && medication.name != null && !medication.name.isBlank()) name = medication.name;
        return json.writeValueAsString(Map.of(
                "title", "Hora do medicamento",
                "body", name,
                "doseId", dose.id.toString(),
                "medicationId", dose.medicationId.toString()));
    }

    private void remove(PushDeviceEntity device) {
        NotificationLogEntity.delete("deviceId", device.id);
        device.delete();
    }

    private boolean configured() {
        return !publicKey.isBlank() && !privateKey.isBlank()
                && !publicKey.equals("not-configured") && !privateKey.equals("not-configured");
    }

    private PushService service() throws Exception {
        if (pushService == null) {
            synchronized (this) {
                if (pushService == null) {
                    if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null)
                        Security.addProvider(new BouncyCastleProvider());
                    pushService = new PushService(publicKey, privateKey, subject);
                }
            }
        }
        return pushService;
    }
}
