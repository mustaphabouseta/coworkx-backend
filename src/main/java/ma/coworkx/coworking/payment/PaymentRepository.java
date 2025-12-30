package ma.coworkx.coworking.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /**
     * Find payment by reservation ID
     */
    Optional<Payment> findByReservationId(Long reservationId);

    /**
     * Find all payments for a specific user (via their reservations)
     */
    @Query("""
        SELECT p FROM Payment p
        WHERE p.reservation.user.id = :userId
        ORDER BY p.createdAt DESC
    """)
    List<Payment> findByUserId(Long userId);

    /**
     * Check if a reservation already has a payment
     */
    boolean existsByReservationId(Long reservationId);
}
