package ticketflow.bookingservice.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class EventResponse {

    private Long id;
    private String name;
    private String location;
    private Instant eventDate;
    private BigDecimal price;
    private Integer totalTickets;
    private Integer availableTickets;
    private String status;

    public EventResponse() {}

    public Long getId()                    { return id; }
    public void setId(Long id)             { this.id = id; }
    public String getName()                { return name; }
    public void setName(String name)       { this.name = name; }
    public String getLocation()            { return location; }
    public void setLocation(String l)      { this.location = l; }
    public Instant getEventDate()          { return eventDate; }
    public void setEventDate(Instant d)    { this.eventDate = d; }
    public BigDecimal getPrice()           { return price; }
    public void setPrice(BigDecimal p)     { this.price = p; }
    public Integer getTotalTickets()       { return totalTickets; }
    public void setTotalTickets(Integer t) { this.totalTickets = t; }
    public Integer getAvailableTickets()   { return availableTickets; }
    public void setAvailableTickets(Integer a) { this.availableTickets = a; }
    public String getStatus()              { return status; }
    public void setStatus(String s)        { this.status = s; }
}
