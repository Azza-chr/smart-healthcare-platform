package tn.smarthealth.grpctelemetry.endpoint;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.util.NoSuchElementException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.grpc.server.service.GrpcService;
import tn.smarthealth.grpctelemetry.grpc.Alert;
import tn.smarthealth.grpctelemetry.grpc.StreamSummary;
import tn.smarthealth.grpctelemetry.grpc.SubscribeRequest;
import tn.smarthealth.grpctelemetry.grpc.TelemetryGrpc;
import tn.smarthealth.grpctelemetry.grpc.VitalSample;
import tn.smarthealth.grpctelemetry.service.AlertBroadcaster;
import tn.smarthealth.grpctelemetry.service.DetectionService;

@GrpcService
public class TelemetryGrpcService extends TelemetryGrpc.TelemetryImplBase {

    private static final Logger log = LoggerFactory.getLogger(TelemetryGrpcService.class);

    private final DetectionService detection;
    private final AlertBroadcaster broadcaster;

    public TelemetryGrpcService(DetectionService detection, AlertBroadcaster broadcaster) {
        this.detection = detection;
        this.broadcaster = broadcaster;
    }

    @Override
    public StreamObserver<VitalSample> streamVitals(StreamObserver<StreamSummary> responseObserver) {
        return new StreamObserver<>() {
            private int received;
            private int raised;
            private boolean failed;

            @Override
            public void onNext(VitalSample sample) {
                if (failed) {
                    return;
                }
                try {
                    raised += detection.process(sample);
                    received++;
                } catch (NoSuchElementException e) {
                    fail(Status.NOT_FOUND, e);
                } catch (IllegalArgumentException e) {
                    fail(Status.INVALID_ARGUMENT, e);
                } catch (IllegalStateException e) {
                    fail(Status.FAILED_PRECONDITION, e);
                } catch (RuntimeException e) {
                    log.error("Erreur pendant le traitement d'un échantillon", e);
                    fail(Status.INTERNAL, e);
                }
            }

            private void fail(Status status, Exception e) {
                failed = true;
                responseObserver.onError(status.withDescription(e.getMessage()).asRuntimeException());
            }

            @Override
            public void onError(Throwable t) {
                log.info("Flux capteur interrompu après {} échantillon(s) : {}", received, t.getMessage());
            }

            @Override
            public void onCompleted() {
                if (failed) {
                    return;
                }
                responseObserver.onNext(StreamSummary.newBuilder()
                        .setSamplesReceived(received)
                        .setAlertsRaised(raised)
                        .build());
                responseObserver.onCompleted();
            }
        };
    }

    @Override
    public void subscribeAlerts(SubscribeRequest request, StreamObserver<Alert> responseObserver) {
        // The call stays open: alerts are pushed as they are raised.
        broadcaster.subscribe(responseObserver);
    }
}