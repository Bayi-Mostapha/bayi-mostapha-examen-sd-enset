package ma.enset.poc.transfer.event;

public class TransferExecutedEvent {
    private String id;

    public TransferExecutedEvent() {
    }

    public TransferExecutedEvent(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}