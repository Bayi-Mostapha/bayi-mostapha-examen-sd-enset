package ma.enset.poc.transfer.event;

public class TransferRejectedEvent {
    private String id;
    private String reason;

    public TransferRejectedEvent() {
    }

    public TransferRejectedEvent(String id, String reason) {
        this.id = id;
        this.reason = reason;
    }

    public String getId() {
        return id;
    }

    public String getReason() {
        return reason;
    }
}