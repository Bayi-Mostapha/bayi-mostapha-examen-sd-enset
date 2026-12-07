package ma.enset.poc.transfer.event;

public class TransferCanceledEvent {
    private String id;

    public TransferCanceledEvent() {
    }

    public TransferCanceledEvent(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}