package tn.smarthealth.orchestrator.workflow;

public record AlertInfo(String alertId, String patientId, String type, String level, String message) {

    public AlertInfo {
        type = type == null ? "" : type;
        level = level == null ? "" : level;
        message = message == null ? "" : message;
    }
}