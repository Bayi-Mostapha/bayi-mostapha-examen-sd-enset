package ma.enset.poc.beneficiary.rest;

import org.axonframework.eventhandling.EventMessage;
import org.axonframework.eventhandling.DomainEventMessage;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryEventsController {
    private final EventStore eventStore;

    public BeneficiaryEventsController(EventStore eventStore) {
        this.eventStore = eventStore;
    }

    @GetMapping("/{id}/events")
    public ResponseEntity<List<Map<String, Object>>> getEvents(@PathVariable String id) {
        List<Map<String, Object>> result = new ArrayList<>();
        try (Stream<? extends EventMessage<?>> stream = eventStore.readEvents(id).asStream()) {
            stream.forEach(msg -> {
                Map<String, Object> item = new HashMap<>();
                if (msg instanceof DomainEventMessage<?> dem) {
                    item.put("sequence", dem.getSequenceNumber());
                } else {
                    item.put("sequence", null);
                }
                item.put("type", msg.getPayloadType() != null ? msg.getPayloadType().getSimpleName() : msg.getPayload().getClass().getSimpleName());
                Instant ts = msg.getTimestamp();
                item.put("timestamp", ts != null ? ts.toString() : null);
                item.put("payload", msg.getPayload());
                result.add(item);
            });
        } catch (Exception e) {
            // if aggregate not found, return empty list
        }
        return ResponseEntity.ok(result);
    }
}