package ticketflow.bookingservice.dto;

import ticketflow.bookingservice.entity.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class BookingResponse {

    private Long id;
    private Long customerId;
    private Long eventId;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    private LocalDateTime bookingDate;
    private LocalDateTime expiresAt;
    private BookingStatus status;

    public BookingResponse() {}

    public Long getId()                       { return id; }
    public void setId(Long id)                { this.id = id; }
    public Long getCustomerId()               { return customerId; }
    public void setCustomerId(Long v)         { this.customerId = v; }
    public Long getEventId()                  { return eventId; }
    public void setEventId(Long v)            { this.eventId = v; }
    public Integer getQuantity()              { return quantity; }
    public void setQuantity(Integer v)        { this.quantity = v; }
    public BigDecimal getUnitPrice()          { return unitPrice; }
    public void setUnitPrice(BigDecimal v)    { this.unitPrice = v; }
    public BigDecimal getTotalPrice()         { return totalPrice; }
    public void setTotalPrice(BigDecimal v)   { this.totalPrice = v; }
    public LocalDateTime getBookingDate()     { return bookingDate; }
    public void setBookingDate(LocalDateTime v){ this.bookingDate = v; }
    public LocalDateTime getExpiresAt()       { return expiresAt; }
    public void setExpiresAt(LocalDateTime v) { this.expiresAt = v; }
    public BookingStatus getStatus()          { return status; }
    public void setStatus(BookingStatus v)    { this.status = v; }
}
