package ms.ensaj.client.Kafka;

import java.time.Instant;
import java.util.UUID;

public class ClientDeletedEvent {
    private String eventId;
    private Long clientId;
    private Instant occurredAt;

    // Default constructor (required for Jackson deserialization)
    public ClientDeletedEvent() {
    }

    public ClientDeletedEvent(String eventId, Long clientId, Instant occurredAt) {
        this.eventId = eventId;
        this.clientId = clientId;
        this.occurredAt = occurredAt;
    }

    public static ClientDeletedEvent of(Long clientId) {
        return new ClientDeletedEvent(
                UUID.randomUUID().toString(),
                clientId,
                Instant.now()
        );
    }

    // Getters and Setters
    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Instant occurredAt) {
        this.occurredAt = occurredAt;
    }

    @Override
    public String toString() {
        return "ClientDeletedEvent{" +
                "eventId='" + eventId + '\'' +
                ", clientId=" + clientId +
                ", occurredAt=" + occurredAt +
                '}';
    }
}
