package ma.coworkx.coworking.reservation;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // حجوزات ديال user
    List<Reservation> findByUserId(Long userId);

    /**
     * Check overlapping reservations for the same room.
     *
     * Overlap condition:
     * existing.startTime < newEnd AND existing.endTime > newStart
     */
    @Query("""
        SELECT r FROM Reservation r
        WHERE r.room.id = :roomId
          AND r.status <> ma.coworkx.coworking.reservation.ReservationStatus.CANCELLED
          AND (r.startTime < :endTime AND r.endTime > :startTime)
    """)
    List<Reservation> findOverlappingReservations(
            @Param("roomId") Long roomId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}


