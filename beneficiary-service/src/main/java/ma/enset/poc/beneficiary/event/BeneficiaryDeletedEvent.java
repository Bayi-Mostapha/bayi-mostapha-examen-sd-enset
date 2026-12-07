package ma.enset.poc.beneficiary.event;

public class BeneficiaryDeletedEvent {
    private String id;

    public BeneficiaryDeletedEvent() {
    }

    public BeneficiaryDeletedEvent(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}