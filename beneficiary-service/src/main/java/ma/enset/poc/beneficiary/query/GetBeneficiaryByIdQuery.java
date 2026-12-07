package ma.enset.poc.beneficiary.query;

public class GetBeneficiaryByIdQuery {
    private String id;

    public GetBeneficiaryByIdQuery(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}