package tn.smarthealth.grpctelemetry.service;

import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tn.smarthealth.grpctelemetry.grpc.Alert;

@Component
public class AlertBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(AlertBroadcaster.class);

    private final Set<ServerCallStreamObserver<Alert>> subscribers = ConcurrentHashMap.newKeySet();

    public void subscribe(StreamObserver<Alert> observer) {
        ServerCallStreamObserver<Alert> subscriber = (ServerCallStreamObserver<Alert>) observer;
        subscriber.setOnCancelHandler(() -> {
            subscribers.remove(subscriber);
            log.info("Abonné aux alertes parti ({} restant(s))", subscribers.size());
        });
        subscribers.add(subscriber);
        log.info("Nouvel abonné aux alertes ({} au total)", subscribers.size());
    }

    public void publish(Alert alert) {
        for (ServerCallStreamObserver<Alert> subscriber : subscribers) {
            if (subscriber.isCancelled()) {
                subscribers.remove(subscriber);
                continue;
            }
            // a StreamObserver is not thread-safe: one sender at a time
            synchronized (subscriber) {
                try {
                    subscriber.onNext(alert);
                } catch (RuntimeException e) {
                    subscribers.remove(subscriber);
                }
            }
        }
    }
}