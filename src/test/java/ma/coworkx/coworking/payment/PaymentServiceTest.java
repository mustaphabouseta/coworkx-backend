package ma.coworkx.coworking.payment;

import ma.coworkx.coworking.payment.Payment;
import ma.coworkx.coworking.payment.PaymentRepository;
import ma.coworkx.coworking.payment.PaymentService;
import ma.coworkx.coworking.payment.PaymentServiceImpl;
import ma.coworkx.coworking.reservation.Reservation;
import ma.coworkx.coworking.reservation.ReservationRepository;
import ma.coworkx.coworking.reservation.ReservationStatus;
import ma.coworkx.coworking.room.Room;
import ma.coworkx.coworking.room.RoomType;
import ma.coworkx.user.Role;
import ma.coworkx.user.User;
import ma.coworkx.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private User testUser;
    private User testAdmin;
    private Room testRoom;
    private Reservation testReservation;
    private Payment testPayment;

    @BeforeEach
    void setUp() {
        // Setup test user
        testUser = User.builder()
                .id(1L)
                .email("user@example.com")
                .password("password")
                .role(Role.ROLE_USER)
                .build();

        testAdmin = User.builder()
                .id(2L)
                .email("admin@example.com")
                .password("admin")
                .role(Role.ROLE_ADMIN)
                .build();

        testRoom = Room.builder()
                .id(1L)
                .name("Meeting Room A")
                .type(RoomType.MEETING_ROOM)
                .capacity(10)
                .pricePerHour(new BigDecimal("50.00"))
                .build();


        // Setup test reservation
        LocalDateTime startTime = LocalDateTime.now().plusDays(1);
        LocalDateTime endTime = LocalDateTime.now().plusDays(1).plusHours(2);

        testReservation = Reservation.builder()
                .id(1L)
                .room(testRoom)
                .user(testUser)
                .startTime(startTime)
                .endTime(endTime)
                .status(ReservationStatus.PENDING_PAYMENT)
                .totalPrice(new BigDecimal("100.00"))
                .build();

        // Setup test payment
        testPayment = Payment.builder()
                .id(1L)
                .amount(new BigDecimal("100.00"))
                .method(PaymentMethod.CARD)
                .status(PaymentStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .reservation(testReservation)
                .build();
    }

    // ========== SCENARIO 1: createPayment calculates correct amount ==========

    @Test
    void createPayment_CalculatesCorrectAmount_AndStoresInReservation() {
        // Arrange
        CreatePaymentRequest request = new CreatePaymentRequest(1L, PaymentMethod.CARD);

        when(reservationRepository.findById(1L)).thenReturn(Optional.of(testReservation));
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        when(paymentRepository.existsByReservationId(1L)).thenReturn(false);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(1L);
            return payment;
        });
        when(reservationRepository.save(any(Reservation.class))).thenReturn(testReservation);

        // Act
        PaymentResponse response = paymentService.createPayment(request);

        // Assert
        assertNotNull(response);
        assertEquals(new BigDecimal("100.00"), response.getAmount());
        assertEquals(PaymentMethod.CARD.name(), response.getMethod());
        assertEquals(PaymentStatus.PENDING.name(), response.getStatus());
        assertEquals(1L, response.getReservationId());

        // Verify totalPrice was stored in reservation
        assertEquals(new BigDecimal("100.00"), testReservation.getTotalPrice());

        verify(paymentRepository).save(argThat(p ->
                p.getAmount().compareTo(new BigDecimal("100.00")) == 0 &&
                        p.getMethod() == PaymentMethod.CARD &&
                        p.getStatus() == PaymentStatus.PENDING
        ));
        verify(reservationRepository).save(testReservation);
    }

    @Test
    void createPayment_WithPartialHours_CalculatesCorrectAmount() {
        // Arrange: 2 hours 7 minutes should round to 2.25 hours
        testReservation.setStartTime(LocalDateTime.now().plusDays(1).withMinute(0).withSecond(0));
        testReservation.setEndTime(testReservation.getStartTime().plusHours(2).plusMinutes(7));

        CreatePaymentRequest request = new CreatePaymentRequest(1L, PaymentMethod.CARD);

        when(reservationRepository.findById(1L)).thenReturn(Optional.of(testReservation));
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        when(paymentRepository.existsByReservationId(1L)).thenReturn(false);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reservationRepository.save(any(Reservation.class))).thenReturn(testReservation);

        // Act
        PaymentResponse response = paymentService.createPayment(request);

        // Assert: 2.25 hours * $50 = $112.50
        assertEquals(new BigDecimal("112.50"), response.getAmount());
        assertEquals(new BigDecimal("112.50"), testReservation.getTotalPrice());
    }

    // ========== SCENARIO 2: confirmPayment sets PAID and reservation CONFIRMED ==========

    @Test
    void confirmPayment_SetsPaidAndConfirmsReservation() {
        // Arrange
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(testPayment));
        when(paymentRepository.save(any(Payment.class))).thenReturn(testPayment);
        when(reservationRepository.save(any(Reservation.class))).thenReturn(testReservation);

        // Act
        PaymentResponse response = paymentService.confirmPayment(1L);

        // Assert
        assertNotNull(response);
        assertEquals(PaymentStatus.PAID.name(), response.getStatus());
        assertEquals(ReservationStatus.CONFIRMED, testReservation.getStatus());

        verify(paymentRepository).save(argThat(p -> p.getStatus() == PaymentStatus.PAID));
        verify(reservationRepository).save(argThat(r -> r.getStatus() == ReservationStatus.CONFIRMED));
    }

    @Test
    void confirmPayment_ThrowsException_WhenAlreadyPaid() {
        // Arrange
        testPayment.setStatus(PaymentStatus.PAID);
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(testPayment));

        // Act & Assert
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> paymentService.confirmPayment(1L));

        assertTrue(exception.getMessage().contains("already PAID"));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void confirmPayment_ThrowsException_WhenFailed() {
        // Arrange
        testPayment.setStatus(PaymentStatus.FAILED);
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(testPayment));

        // Act & Assert
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> paymentService.confirmPayment(1L));

        assertTrue(exception.getMessage().contains("FAILED"));
        verify(paymentRepository, never()).save(any());
    }

    // ========== SCENARIO 3: failPayment sets FAILED ==========

    @Test
    void failPayment_SetsFailedStatus() {
        // Arrange
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(testPayment));
        when(paymentRepository.save(any(Payment.class))).thenReturn(testPayment);

        // Act
        PaymentResponse response = paymentService.failPayment(1L);

        // Assert
        assertNotNull(response);
        assertEquals(PaymentStatus.FAILED.name(), response.getStatus());
        assertEquals(ReservationStatus.PENDING_PAYMENT, testReservation.getStatus());

        verify(paymentRepository).save(argThat(p -> p.getStatus() == PaymentStatus.FAILED));
        verify(reservationRepository, never()).save(any()); // Reservation should NOT be updated
    }

    @Test
    void failPayment_ThrowsException_WhenAlreadyPaid() {
        // Arrange
        testPayment.setStatus(PaymentStatus.PAID);
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(testPayment));

        // Act & Assert
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> paymentService.failPayment(1L));

        assertTrue(exception.getMessage().contains("PAID"));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void failPayment_ReturnsSameResponse_WhenAlreadyFailed() {
        // Arrange
        testPayment.setStatus(PaymentStatus.FAILED);
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(testPayment));

        // Act
        PaymentResponse response = paymentService.failPayment(1L);

        // Assert
        assertNotNull(response);
        assertEquals(PaymentStatus.FAILED.name(), response.getStatus());
        verify(paymentRepository, never()).save(any());
    }

    // ========== Ownership Checks ==========

    @Test
    void getPaymentById_ThrowsSecurityException_WhenUserNotOwner() {
        // Arrange
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(testPayment));
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));

        // Act & Assert
        SecurityException exception = assertThrows(SecurityException.class,
                () -> paymentService.getPaymentById(1L));

        assertTrue(exception.getMessage().contains("own payments"));
    }

    @Test
    void getPaymentById_AllowsAdmin() {
        // Arrange
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(testPayment));
        when(userRepository.findByEmail(testAdmin.getEmail())).thenReturn(Optional.of(testAdmin));

        // Act
        PaymentResponse response = paymentService.getPaymentById(1L);

        // Assert - Admin can access any payment
        assertNotNull(response);
        assertEquals(1L, response.getId());
    }

    // ========== Edge Cases ==========

    @Test
    void createPayment_ReturnsZero_WhenRoomPriceIsZero() {
        // Arrange
        testRoom.setPricePerHour(BigDecimal.ZERO);
        CreatePaymentRequest request = new CreatePaymentRequest(1L, PaymentMethod.CASH);

        when(reservationRepository.findById(1L)).thenReturn(Optional.of(testReservation));
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        when(paymentRepository.existsByReservationId(1L)).thenReturn(false);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reservationRepository.save(any(Reservation.class))).thenReturn(testReservation);

        // Act
        PaymentResponse response = paymentService.createPayment(request);

        // Assert
        assertNotNull(response);
        assertEquals(BigDecimal.ZERO, response.getAmount());
        assertEquals(BigDecimal.ZERO, testReservation.getTotalPrice());
    }

    @Test
    void createPayment_ThrowsException_WhenPaymentAlreadyExists() {
        // Arrange
        CreatePaymentRequest request = new CreatePaymentRequest(1L, PaymentMethod.CARD);

        when(reservationRepository.findById(1L)).thenReturn(Optional.of(testReservation));
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        when(paymentRepository.existsByReservationId(1L)).thenReturn(true);

        // Act & Assert
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> paymentService.createPayment(request));

        assertTrue(exception.getMessage().contains("already exists"));
        verify(paymentRepository, never()).save(any());
    }
}
