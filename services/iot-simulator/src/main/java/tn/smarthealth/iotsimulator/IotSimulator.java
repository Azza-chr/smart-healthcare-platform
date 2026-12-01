package tn.smarthealth.iotsimulator;

import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.netty.NettyChannelBuilder;
import io.grpc.stub.StreamObserver;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import tn.smarthealth.grpctelemetry.grpc.Alert;
import tn.smarthealth.grpctelemetry.grpc.StreamSummary;
import tn.smarthealth.grpctelemetry.grpc.SubscribeRequest;
import tn.smarthealth.grpctelemetry.grpc.TelemetryGrpc;
import tn.smarthealth.grpctelemetry.grpc.VitalSample;

/**
 * Usage:
 *   <profile> <patientId> [seconds]   stream one sample per second (default 30 s)
 *   listen                            print the alerts pushed by the service
 * Profiles: normal, spike, tachycardia, respiratory, fall, fever
 */
public class IotSimulator {

    private static final Set<String> PROFILES =
            Set.of("normal", "spike", "tachycardia", "respiratory", "fall", "fever");

    public static void main(String[] args) throws Exception {
        boolean listen = args.length == 1 && args[0].equals("listen");
        if (!listen && (args.length < 2 || !PROFILES.contains(args[0]))) {
            System.out.println("Usage : <normal|spike|tachycardia|respiratory|fall|fever> <patientId> [secondes]");
            System.out.println("        listen");
            return;
        }
        String host = System.getenv().getOrDefault("TELEMETRY_HOST", "localhost");
        int port = Integer.parseInt(System.getenv().getOrDefault("TELEMETRY_PORT", "9090"));
        ManagedChannel channel = NettyChannelBuilder.forAddress(host, port).usePlaintext().build();
        try {
            if (listen) {
                listen(channel);
            } else {
                int seconds = args.length > 2 ? Integer.parseInt(args[2]) : 30;
                stream(channel, args[0], args[1], seconds);
            }
        } finally {
            channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private static void listen(ManagedChannel channel) throws InterruptedException {
        CountDownLatch end = new CountDownLatch(1);
        TelemetryGrpc.newStub(channel).subscribeAlerts(
                SubscribeRequest.newBuilder().setSubscriberId("simulator-listener").build(),
                new StreamObserver<Alert>() {
                    @Override
                    public void onNext(Alert a) {
                        System.out.printf("ALERTE %s %s patient=%s valeur=%s : %s%n",
                                a.getLevel(), a.getType(), a.getPatientId(), a.getValue(), a.getMessage());
                    }

                    @Override
                    public void onError(Throwable t) {
                        System.out.println("Abonnement terminé : " + Status.fromThrowable(t));
                        end.countDown();
                    }

                    @Override
                    public void onCompleted() {
                        end.countDown();
                    }
                });
        System.out.println("En écoute des alertes (Ctrl+C pour arrêter)...");
        end.await();
    }

    private static void stream(ManagedChannel channel, String profile, String patientId, int seconds)
            throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        StreamObserver<VitalSample> out = TelemetryGrpc.newStub(channel).streamVitals(
                new StreamObserver<StreamSummary>() {
                    @Override
                    public void onNext(StreamSummary s) {
                        System.out.printf("Résumé : %d échantillon(s) reçu(s), %d alerte(s) levée(s)%n",
                                s.getSamplesReceived(), s.getAlertsRaised());
                    }

                    @Override
                    public void onError(Throwable t) {
                        System.out.println("Erreur du serveur : " + Status.fromThrowable(t));
                        done.countDown();
                    }

                    @Override
                    public void onCompleted() {
                        done.countDown();
                    }
                });
        System.out.printf("Profil %s, patient %s, %d s%n", profile, patientId, seconds);
        try {
            for (int i = 0; i < seconds && done.getCount() > 0; i++) {
                out.onNext(sample(profile, patientId, i));
                Thread.sleep(1000);
            }
            if (done.getCount() > 0) {
                out.onCompleted();
            }
        } catch (RuntimeException e) {
            System.out.println("Envoi interrompu : " + e.getMessage());
        }
        done.await(10, TimeUnit.SECONDS);
    }

    /** Every field is always sent: in proto3 a missing field would read as 0. */
    private static VitalSample sample(String profile, String patientId, int i) {
        int heartRate = 72 + (i % 5);
        int spo2 = 98;
        double temperature = 36.8;
        boolean fall = false;
        switch (profile) {
            case "spike" -> { if (i == 5) heartRate = 160; }          // one isolated spike
            case "tachycardia" -> heartRate = 155 + (i % 10);          // above 150 every second
            case "respiratory" -> spo2 = 85 + (i % 4);                 // below 90 every second
            case "fall" -> fall = (i == 5);                            // one fall at second 5
            case "fever" -> temperature = 40.0;                        // above 39.5 every second
            default -> { }                                             // normal
        }
        return VitalSample.newBuilder()
                .setPatientId(patientId)
                .setSensorId("CAP-" + patientId)
                .setTimestamp(System.currentTimeMillis())
                .setHeartRate(heartRate)
                .setSpo2(spo2)
                .setTemperature(temperature)
                .setFallDetected(fall)
                .build();
    }
}