package ticketflow.bookingservice.client;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import ticketflow.bookingservice.dto.EventResponse;

@Component
public class EventClientFallbackFactory implements FallbackFactory<EventClient> {

    @Override
    public EventClient create(Throwable cause) {
        return new EventClient() {
            @Override
            public EventResponse getById(Long id) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Event service unavailable: " + cause.getMessage());
            }

            @Override
            public void reserveSeats(Long id, int quantity) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Event service unavailable — cannot reserve seats");
            }

            @Override
            public void releaseSeats(Long id, int quantity) {
                // best-effort — log only, don't fail
            }
        };
    }
}
