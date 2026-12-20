package ticketflow.event_service.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record EventRequest(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 150)
        String name,

        String description,

        @NotBlank(message = "Le lieu est obligatoire")
        @Size(max = 255)
        String location,

        @NotNull(message = "La date est obligatoire")
        @Future(message = "La date doit être dans le futur")
        Instant eventDate,

        @NotNull(message = "Le prix est obligatoire")
        @DecimalMin(value = "0.00",
                message = "Le prix doit être positif ou nul")
        @Digits(integer = 8, fraction = 2)
        BigDecimal price,

        @NotNull(message = "La capacité est obligatoire")
        @Positive(message = "La capacité doit être supérieure à zéro")
        Integer totalTickets

) {
}