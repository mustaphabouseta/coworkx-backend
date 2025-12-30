package ma.coworkx.coworking.payment;

import ma.coworkx.coworking.payment.CreatePaymentRequest;
import ma.coworkx.coworking.payment.PaymentResponse;

import java.util.List;

public interface PaymentService {

    /**
     * Create a new payment for a reservation
     * Amount is calculated automatically based on reservation duration and room price
     */
    PaymentResponse createPayment(CreatePaymentRequest request);

    /**
     * Confirm payment - sets status to PAID and confirms the reservation
     */
    PaymentResponse confirmPayment(Long paymentId);

    /**
     * Mark payment as FAILED
     */
    PaymentResponse failPayment(Long paymentId);

    /**
     * Get all payments for the current user
     */
    List<PaymentResponse> getMyPayments();

    /**
     * Get all payments (admin only)
     */
    List<PaymentResponse> getAllPayments();

    /**
     * Get payment by ID
     */
    PaymentResponse getPaymentById(Long paymentId);
}
