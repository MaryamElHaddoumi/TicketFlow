package ticketflow.bookingservice.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private Long eventId;

    @Column(nullable = false)
    private Integer quantity;

    @Column(precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Column(nullable = false)
    private LocalDateTime bookingDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime expiresAt;

    public Booking() {}

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null)   createdAt   = now;
        if (bookingDate == null) bookingDate  = now;
        if (status == null)      status       = BookingStatus.PENDING;
        // expiration 15 minutes après création
        if (expiresAt == null && status == BookingStatus.PENDING) {
            expiresAt = now.plusMinutes(15);
        }
    }

    // ── Getters / Setters ─────────────────────────────────────────────────
    public Long getId()                        { return id; }
    public void setId(Long id)                 { this.id = id; }
    public Long getCustomerId()                { return customerId; }
    public void setCustomerId(Long v)          { this.customerId = v; }
    public Long getEventId()                   { return eventId; }
    public void setEventId(Long v)             { this.eventId = v; }
    public Integer getQuantity()               { return quantity; }
    public void setQuantity(Integer v)         { this.quantity = v; }
    public BigDecimal getUnitPrice()           { return unitPrice; }
    public void setUnitPrice(BigDecimal v)     { this.unitPrice = v; }
    public BigDecimal getTotalPrice()          { return totalPrice; }
    public void setTotalPrice(BigDecimal v)    { this.totalPrice = v; }
    public LocalDateTime getBookingDate()      { return bookingDate; }
    public void setBookingDate(LocalDateTime v){ this.bookingDate = v; }
    public BookingStatus getStatus()           { return status; }
    public void setStatus(BookingStatus v)     { this.status = v; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public LocalDateTime getExpiresAt()        { return expiresAt; }
    public void setExpiresAt(LocalDateTime v)  { this.expiresAt = v; }
}
