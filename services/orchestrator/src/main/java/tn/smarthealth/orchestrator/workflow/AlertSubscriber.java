package tn.smarthealth.orchestrator.workflow;

import io.grpc.ManagedChannel;
import io.grpc.netty.NettyChannelBuilder;
import io.grpc.stub.StreamObserver;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import tn.smarthealth.grpctelemetry.grpc.Alert;
import tn.smarthealth.grpctelemetry.grpc.SubscribeRequest;
import tn.smarthealth.grpctelemetry.grpc.TelemetryGrpc;

@Component
public class AlertSubscriber {

    private static final Logger log = LoggerFactory.getLogger(AlertSubscriber.class);

    private final WorkflowService workflows;
    private final String host;
    private final int port;
    private final String triggerLevel;
    private final ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private volatile ManagedChannel channel;
    private volatile boolean stopping;

    public AlertSubscriber(WorkflowService workflows,
                           @Value("${telemetry.host}") String host,
                           @Value("${telemetry.port}") int port,
                           @Value("${orchestrator.trigger-level}") String triggerLevel) {
        this.workflows = workflows;
        this.host = host;
        this.port = port;
        this.triggerLevel = triggerLevel;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        connect();
    }

    private void connect() {
        if (stopping) {
            return;
        }
        log.info("Abonnement aux alertes sur {}:{}", host, port);
        channel = NettyChannelBuilder.forAddress(host, port).usePlaintext().build();
        TelemetryGrpc.newStub(channel).subscribeAlerts(
                SubscribeRequest.newBuilder().setSubscriberId("orchestrator").build(),
                new StreamObserver<Alert>() {
                    @Override
                    public void onNext(Alert alert) {
                        if (!triggerLevel.equals(alert.getLevel())) {
                            log.info("Alerte {} de niveau {} : pas de workflow", alert.getAlertId(), alert.getLevel());
                            return;
                        }
                        AlertInfo info = new AlertInfo(alert.getAlertId(), alert.getPatientId(),
                                alert.getType(), alert.getLevel(), alert.getMessage());
                        // the workflow takes seconds: never block the gRPC thread
                        workers.submit(() -> {
                            try {
                                workflows.run(info);
                            } catch (RuntimeException e) {
                                log.error("Workflow de l'alerte {} en erreur", info.alertId(), e);
                            }
                        });
                    }

                    @Override
                    public void onError(Throwable t) {
                        log.warn("Abonnement perdu ({}), nouvelle tentative dans 5 s", t.getMessage());
                        reconnect();
                    }

                    @Override
                    public void onCompleted() {
                        reconnect();
                    }
                });
    }

    private void reconnect() {
        ManagedChannel old = channel;
        if (old != null) {
            old.shutdownNow();
        }
        if (!stopping) {
            scheduler.schedule(this::connect, 5, TimeUnit.SECONDS);
        }
    }

    @PreDestroy
    public void stop() {
        stopping = true;
        if (channel != null) {
            channel.shutdownNow();
        }
        scheduler.shutdownNow();
        workers.shutdown();
    }
}