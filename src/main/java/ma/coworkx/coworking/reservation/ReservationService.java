package ma.coworkx.coworking.reservation;

import ma.coworkx.coworking.reservation.dto.CreateReservationRequest;
import ma.coworkx.coworking.reservation.dto.ReservationResponse;

import java.util.List;

public interface ReservationService {

    ReservationResponse create(CreateReservationRequest request);

    List<ReservationResponse> myReservations();

    List<ReservationResponse> allReservations();

    ReservationResponse cancel(Long reservationId);
}
