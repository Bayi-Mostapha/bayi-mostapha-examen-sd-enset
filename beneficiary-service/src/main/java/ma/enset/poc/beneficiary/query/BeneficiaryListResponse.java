package ma.enset.poc.beneficiary.query;

import ma.enset.poc.beneficiary.rest.BeneficiaryDto;

import java.util.List;

/**
 * Concrete wrapper for the result of {@link GetAllBeneficiariesQuery}.
 * A distributed (Axon Server) query must return a concrete type: a bare
 * {@code List<BeneficiaryDto>} loses its element type through serialization.
 */
public class BeneficiaryListResponse {
    private List<BeneficiaryDto> items;

    public BeneficiaryListResponse() {
    }

    public BeneficiaryListResponse(List<BeneficiaryDto> items) {
        this.items = items;
    }

    public List<BeneficiaryDto> getItems() {
        return items;
    }

    public void setItems(List<BeneficiaryDto> items) {
        this.items = items;
    }
}
