package ma.enset.poc.transfer.query;

public class GetTransfersQuery {
    private String status;
    private String beneficiaryId;

    public GetTransfersQuery(String status, String beneficiaryId) {
        this.status = status;
        this.beneficiaryId = beneficiaryId;
    }

    public String getStatus() {
        return status;
    }

    public String getBeneficiaryId() {
        return beneficiaryId;
    }
}