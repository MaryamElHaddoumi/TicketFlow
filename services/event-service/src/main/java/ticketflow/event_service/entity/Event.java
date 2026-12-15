package ticketflow.event_service.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String location;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private LocalDateTime eventDate;

    @Column(nullable = false)
    private Integer totalCapacity;

    @Column(nullable = false)
    private Integer availableSeats;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public Event() {}

    // ── Getters ──────────────────────────────────────────────────────────────
    public Long getId()                  { return id; }
    public String getTitle()             { return title; }
    public String getDescription()       { return description; }
    public String getLocation()          { return location; }
    public String getCategory()          { return category; }
    public LocalDateTime getEventDate()  { return eventDate; }
    public Integer getTotalCapacity()    { return totalCapacity; }
    public Integer getAvailableSeats()   { return availableSeats; }
    public BigDecimal getPrice()         { return price; }
    public EventStatus getStatus()       { return status; }
    public LocalDateTime getCreatedAt()  { return createdAt; }
    public LocalDateTime getUpdatedAt()  { return updatedAt; }

    // ── Setters ──────────────────────────────────────────────────────────────
    public void setId(Long id)                          { this.id = id; }
    public void setTitle(String title)                   { this.title = title; }
    public void setDescription(String description)       { this.description = description; }
    public void setLocation(String location)             { this.location = location; }
    public void setCategory(String category)             { this.category = category; }
    public void setEventDate(LocalDateTime eventDate)    { this.eventDate = eventDate; }
    public void setTotalCapacity(Integer totalCapacity)  { this.totalCapacity = totalCapacity; }
    public void setAvailableSeats(Integer availableSeats){ this.availableSeats = availableSeats; }
    public void setPrice(BigDecimal price)               { this.price = price; }
    public void setStatus(EventStatus status)            { this.status = status; }

    // ── Builder ──────────────────────────────────────────────────────────────
    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final Event event = new Event();

        public Builder title(String v)              { event.title = v;           return this; }
        public Builder description(String v)        { event.description = v;     return this; }
        public Builder location(String v)           { event.location = v;        return this; }
        public Builder category(String v)           { event.category = v;        return this; }
        public Builder eventDate(LocalDateTime v)   { event.eventDate = v;       return this; }
        public Builder totalCapacity(Integer v)     { event.totalCapacity = v;   return this; }
        public Builder availableSeats(Integer v)    { event.availableSeats = v;  return this; }
        public Builder price(BigDecimal v)          { event.price = v;           return this; }
        public Builder status(EventStatus v)        { event.status = v;          return this; }
        public Event build()                        { return event; }
    }

    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt  = createdAt;
        if (status == null) status = EventStatus.DRAFT;
        if (availableSeats == null) availableSeats = totalCapacity;
    }

    @PreUpdate
    void preUpdate() { updatedAt = LocalDateTime.now(); }
}
