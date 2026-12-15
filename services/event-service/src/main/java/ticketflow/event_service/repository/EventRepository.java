package ticketflow.event_service.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ticketflow.event_service.entity.Event;
import ticketflow.event_service.entity.EventStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface EventRepository extends JpaRepository<Event, Long> {

    // Catalogue public — événements publiés uniquement
    Page<Event> findByStatus(EventStatus status, Pageable pageable);

    // Recherche combinée (texte + catégorie + ville + fourchette de prix + période)
    @Query("""
        SELECT e FROM Event e
        WHERE e.status = 'PUBLISHED'
          AND (:keyword IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(e.description) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND (:category IS NULL OR LOWER(e.category) = LOWER(:category))
          AND (:location IS NULL OR LOWER(e.location) LIKE LOWER(CONCAT('%', :location, '%')))
          AND (:minPrice IS NULL OR e.price >= :minPrice)
          AND (:maxPrice IS NULL OR e.price <= :maxPrice)
          AND (:from IS NULL OR e.eventDate >= :from)
          AND (:to IS NULL OR e.eventDate <= :to)
        """)
    Page<Event> search(
            @Param("keyword")  String keyword,
            @Param("category") String category,
            @Param("location") String location,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("from")     LocalDateTime from,
            @Param("to")       LocalDateTime to,
            Pageable pageable
    );
}
