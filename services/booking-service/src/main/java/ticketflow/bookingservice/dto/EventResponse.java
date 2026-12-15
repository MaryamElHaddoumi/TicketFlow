package ticketflow.bookingservice.dto;

import java.math.BigDecimal;

/**
 * Réponse renvoyée par l'event-service.
 * Champs alignés sur le schéma SQL TicketFlow_Event.sql.
 */
public class EventResponse {

    private Long id;
    private String name;
    private String location;
    private java.time.LocalDateTime eventDate;
    private BigDecimal price;
    private Integer totalTickets;
    private Integer availableTickets;

    public EventResponse() {}

    // Constructor used by tests & mappers
    public EventResponse(Long id) {
        this.id = id;
    }

    public EventResponse(Long id, String name, String location,
                         java.time.LocalDateTime eventDate,
                         BigDecimal price, Integer totalTickets,
                         Integer availableTickets) {
        this.id               = id;
        this.name             = name;
        this.location         = location;
        this.eventDate        = eventDate;
        this.price            = price;
        this.totalTickets     = totalTickets;
        this.availableTickets = availableTickets;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public java.time.LocalDateTime getEventDate() { return eventDate; }
    public void setEventDate(java.time.LocalDateTime eventDate) { this.eventDate = eventDate; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public Integer getTotalTickets() { return totalTickets; }
    public void setTotalTickets(Integer totalTickets) { this.totalTickets = totalTickets; }

    public Integer getAvailableTickets() { return availableTickets; }
    public void setAvailableTickets(Integer availableTickets) { this.availableTickets = availableTickets; }
}
