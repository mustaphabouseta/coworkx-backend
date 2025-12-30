package ma.coworkx.coworking.reservation;

import ma.coworkx.coworking.reservation.dto.CreateReservationRequest;
import ma.coworkx.coworking.reservation.dto.ReservationResponse;
import ma.coworkx.coworking.room.Room;
import ma.coworkx.coworking.room.RoomRepository;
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
public class ReservationServiceImpl implements ReservationService {

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;

    public ReservationServiceImpl(ReservationRepository reservationRepository,
                                  RoomRepository roomRepository,
                                  UserRepository userRepository) {
        this.reservationRepository = reservationRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public ReservationResponse create(CreateReservationRequest request) {

        LocalDateTime start = request.getStartTime();
        LocalDateTime end = request.getEndTime();

        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("Invalid reservation time range: endTime must be after startTime");
        }

        // Validate reservation is in the future
        if (start.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Reservation start time must be in the future");
        }

        Room room = roomRepository.findById(request.getRoomId())
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + request.getRoomId()));

        User currentUser = getCurrentUser();

        boolean hasOverlap = !reservationRepository
                .findOverlappingReservations(room.getId(), start, end)
                .isEmpty();

        if (hasOverlap) {
            throw new IllegalStateException("Room is already reserved in this time range");
        }

        // Calculate total price based on room's hourly rate
        BigDecimal totalPrice = calculateTotalPrice(room, start, end);

        Reservation reservation = Reservation.builder()
                .room(room)
                .user(currentUser)
                .startTime(start)
                .endTime(end)
                .status(ReservationStatus.PENDING_PAYMENT)
                .totalPrice(totalPrice)
                .build();

        Reservation saved = reservationRepository.save(reservation);

        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponse> myReservations() {
        User currentUser = getCurrentUser();

        return reservationRepository.findByUserId(currentUser.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponse> allReservations() {
        return reservationRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ReservationResponse cancel(Long reservationId) {

        User currentUser = getCurrentUser();

        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("Reservation not found with id: " + reservationId));

        boolean isOwner = reservation.getUser().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() != null && currentUser.getRole().name().equals("ROLE_ADMIN");

        if (!isOwner && !isAdmin) {
            throw new SecurityException("You are not allowed to cancel this reservation");
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        Reservation saved = reservationRepository.save(reservation);

        return toResponse(saved);
    }

    // ----------------- Helpers -----------------

    /**
     * Calculate total price based on room's hourly rate and reservation duration
     */
    private BigDecimal calculateTotalPrice(Room room, LocalDateTime start, LocalDateTime end) {
        BigDecimal pricePerHour = room.getPricePerHour();

        if (pricePerHour == null || pricePerHour.compareTo(BigDecimal.ZERO) <= 0) {
            // Free room if no price is set
            return BigDecimal.ZERO;
        }

        // Calculate duration in hours
        Duration duration = Duration.between(start, end);
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();

        // Calculate partial hours (rounded up to nearest 15 minutes)
        BigDecimal partialHours = BigDecimal.valueOf(hours);
        if (minutes > 0) {
            // Round up to next quarter hour
            int quarterHours = (int) Math.ceil(minutes / 15.0);
            partialHours = partialHours.add(BigDecimal.valueOf(quarterHours * 0.25));
        }

        return pricePerHour.multiply(partialHours).setScale(2, RoundingMode.HALF_UP);
    }

    private ReservationResponse toResponse(Reservation r) {
        return new ReservationResponse(
                r.getId(),
                r.getRoom().getId(),
                r.getUser().getId(),
                r.getStartTime(),
                r.getEndTime(),
                r.getStatus().name(),
                r.getTotalPrice()
        );
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || authentication.getName() == null) {
            throw new SecurityException("Unauthenticated");
        }

        String email = authentication.getName(); // JWT subject

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found with email: " + email));
    }
}
