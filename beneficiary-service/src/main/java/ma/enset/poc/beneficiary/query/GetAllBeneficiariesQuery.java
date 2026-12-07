package ma.enset.poc.beneficiary.query;

public class GetAllBeneficiariesQuery {
    // Jackson (Axon message serializer) refuses to serialize objects without any
    // properties, so the query carries an explicit scope marker.
    private final String scope = "all";

    public String getScope() {
        return scope;
    }
}