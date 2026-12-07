package ma.enset.poc.transfer.query;

public class GetTransferByIdQuery {
    private String id;

    public GetTransferByIdQuery(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}