package ma.enset.poc.transfer.query;

import ma.enset.poc.transfer.rest.TransferDto;

import java.util.List;

/**
 * Concrete wrapper for the result of {@link GetTransfersQuery}.
 * A distributed (Axon Server) query must return a concrete type: a bare
 * {@code List<TransferDto>} loses its element type through serialization.
 */
public class TransferListResponse {
    private List<TransferDto> items;

    public TransferListResponse() {
    }

    public TransferListResponse(List<TransferDto> items) {
        this.items = items;
    }

    public List<TransferDto> getItems() {
        return items;
    }

    public void setItems(List<TransferDto> items) {
        this.items = items;
    }
}
