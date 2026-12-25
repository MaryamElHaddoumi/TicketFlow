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
                throw unavailable(
                        "Event service unavailable: cannot retrieve event",
                        cause
                );
            }

            @Override
            public EventClient.Hold hold(
                    Long id,
                    EventClient.HoldRequest request
            ) {
                throw unavailable(
                        "Event service unavailable: cannot reserve seats",
                        cause
                );
            }

            @Override
            public EventClient.Hold confirm(
                    Long id,
                    String reservationId
            ) {
                throw unavailable(
                        "Event service unavailable: cannot confirm reservation",
                        cause
                );
            }

            @Override
            public EventClient.Hold release(
                    Long id,
                    String reservationId
            ) {
                throw unavailable(
                        "Event service unavailable: cannot release seats",
                        cause
                );
            }
        };
    }

    private ResponseStatusException unavailable(
            String message,
            Throwable cause
    ) {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                message,
                cause
        );
    }
}