package ticketflow.bookingservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "booking")
public class BookingProperties {

    private boolean eventHolds;
    public boolean isEventHolds() { return eventHolds; }
    public void setEventHolds(boolean enabled) { this.eventHolds = enabled; }

    private String currency = "MAD";
    private String simulationResult = "PENDING";

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getSimulationResult() { return simulationResult; }
    public void setSimulationResult(String result) { this.simulationResult = result; }

    private int expirationMinutes = 15;

    /**
     * Si true, la création d'une réservation échoue quand event-service
     * ne retourne pas le prix ou la disponibilité.
     * Passer à false uniquement pour les tests ou le développement local.
     */
    private boolean requireEventData = true;

    public int getExpirationMinutes() { return expirationMinutes; }
    public void setExpirationMinutes(int expirationMinutes) {
        this.expirationMinutes = expirationMinutes;
    }

    public boolean isRequireEventData() { return requireEventData; }
    public void setRequireEventData(boolean requireEventData) {
        this.requireEventData = requireEventData;
    }
}
