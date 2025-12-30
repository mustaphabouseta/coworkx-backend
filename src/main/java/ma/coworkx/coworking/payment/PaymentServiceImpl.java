package ma.coworkx.coworking.payment;

import lombok.RequiredArgsConstructor;
import ma.coworkx.coworking.reservation.Reservation;
import ma.coworkx.coworking.reservation.ReservationRepository;
import ma.coworkx.coworking.reservation.ReservationStatus;
import ma.coworkx.user.User;
import ma.coworkx.user.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public PaymentResponse createPayment(CreatePaymentRequest request) {
        Reservation reservation = reservationRepository.findById(request.getReservationId())
                .orElseThrow(() -> new IllegalArgumentException("Reservation not found with id: " + request.getReservationId()));

        // Ownership check: users can only create payments for their own reservations
        User currentUser = getCurrentUser();
        if (!isUserAdmin(currentUser) && !reservation.getUser().getId().equals(currentUser.getId())) {
            throw new SecurityException("You can only create payments for your own reservations");
        }

        // Validate reservation status
        if (reservation.getStatus() != ReservationStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("Payment can only be created for reservations with PENDING_PAYMENT status. Current status: " + reservation.getStatus());
        }

        // Check if payment already exists for this reservation
        if (paymentRepository.existsByReservationId(reservation.getId())) {
            throw new IllegalStateException("Payment already exists for reservation: " + reservation.getId());
        }

        // Calculate amount based on reservation duration and room price
        BigDecimal amount = calculatePaymentAmount(reservation);

        // Store amount in reservation.totalPrice
        reservation.setTotalPrice(amount);

        Payment payment = Payment.builder()
                .amount(amount)
                .method(request.getMethod())
                .status(PaymentStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .reservation(reservation)
                .build();

        Payment saved = paymentRepository.save(payment);
        reservationRepository.save(reservation);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PaymentResponse confirmPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found with id: " + paymentId));

        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new IllegalStateException("Payment is already PAID");
        }

        if (payment.getStatus() == PaymentStatus.FAILED) {
            throw new IllegalStateException("Cannot confirm a FAILED payment. Please create a new payment.");
        }

        // Update payment status
        payment.setStatus(PaymentStatus.PAID);

        // Confirm the reservation
        Reservation reservation = payment.getReservation();
        reservation.setStatus(ReservationStatus.CONFIRMED);

        paymentRepository.save(payment);
        reservationRepository.save(reservation);

        return toResponse(payment);
    }

    @Override
    @Transactional
    public PaymentResponse failPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found with id: " + paymentId));

        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new IllegalStateException("Cannot mark a PAID payment as FAILED");
        }

        if (payment.getStatus() == PaymentStatus.FAILED) {
            return toResponse(payment); // Already failed, no action needed
        }

        payment.setStatus(PaymentStatus.FAILED);

        // Reservation stays PENDING_PAYMENT when payment fails
        // This allows the user to try again with a new payment

        Payment saved = paymentRepository.save(payment);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getMyPayments() {
        User currentUser = getCurrentUser();
        return paymentRepository.findByUserId(currentUser.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found with id: " + paymentId));

        // Ownership check: users can only view their own payments
        User currentUser = getCurrentUser();
        if (!isUserAdmin(currentUser) && !payment.getReservation().getUser().getId().equals(currentUser.getId())) {
            throw new SecurityException("You can only view your own payments");
        }

        return toResponse(payment);
    }

    // ----------------- Helper Methods -----------------

    /**
     * Calculate payment amount based on reservation duration and room price
     * Uses the same calculation as ReservationService for consistency
     */
    private BigDecimal calculatePaymentAmount(Reservation reservation) {
        BigDecimal pricePerHour = reservation.getRoom().getPricePerHour();

        if (pricePerHour == null || pricePerHour.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        Duration duration = Duration.between(reservation.getStartTime(), reservation.getEndTime());
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();

        BigDecimal partialHours = BigDecimal.valueOf(hours);
        if (minutes > 0) {
            int quarterHours = (int) Math.ceil(minutes / 15.0);
            partialHours = partialHours.add(BigDecimal.valueOf(quarterHours * 0.25));
        }

        return pricePerHour.multiply(partialHours).setScale(2, RoundingMode.HALF_UP);
    }

    private PaymentResponse toResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .amount(payment.getAmount())
                .method(payment.getMethod().name())
                .status(payment.getStatus().name())
                .createdAt(payment.getCreatedAt())
                .reservationId(payment.getReservation().getId())
                .userId(payment.getReservation().getUser().getId())
                .build();
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || authentication.getName() == null) {
            throw new SecurityException("Unauthenticated");
        }

        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found with email: " + email));
    }

    private boolean isUserAdmin(User user) {
        return user.getRole() != null && user.getRole().name().equals("ROLE_ADMIN");
    }
}
