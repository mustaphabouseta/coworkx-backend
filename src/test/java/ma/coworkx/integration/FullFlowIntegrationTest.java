package ma.coworkx.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import ma.coworkx.CoworkxApplication;
import ma.coworkx.coworking.payment.CreatePaymentRequest;
import ma.coworkx.coworking.payment.PaymentMethod;
import ma.coworkx.coworking.payment.PaymentResponse;
import ma.coworkx.coworking.reservation.ReservationStatus;
import ma.coworkx.coworking.reservation.dto.CreateReservationRequest;
import ma.coworkx.coworking.reservation.dto.ReservationResponse;
import ma.coworkx.coworking.room.RoomType;
import ma.coworkx.coworking.room.dto.CreateRoomRequest;
import ma.coworkx.coworking.room.dto.RoomResponse;
import ma.coworkx.coworking.space.dto.CreateSpaceRequest;
import ma.coworkx.coworking.space.dto.SpaceResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = CoworkxApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FullFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() throws Exception {
        // Login as admin
        MvcResult adminLoginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "admin@coworkx.com",
                                    "password": "admin123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andReturn();

        adminToken = objectMapper.readTree(adminLoginResult.getResponse().getContentAsString())
                .get("token").asText();

        // Login as user
        MvcResult userLoginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "user@coworkx.com",
                                    "password": "user123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andReturn();

        userToken = objectMapper.readTree(userLoginResult.getResponse().getContentAsString())
                .get("token").asText();
    }

    @Test
    void testFullFlow() throws Exception {
        // Step 1: Create a space (admin)
        MvcResult spaceResult = mockMvc.perform(post("/api/spaces")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Tech Hub Downtown",
                                    "address": "123 Main St",
                                    "city": "San Francisco",
                                    "country": "USA",
                                    "description": "A modern coworking space"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Tech Hub Downtown"))
                .andReturn();

        Long spaceId = objectMapper.readTree(spaceResult.getResponse().getContentAsString())
                .get("id").asLong();

        // Step 2: Create a room (admin)
        MvcResult roomResult = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "name": "Meeting Room A",
                                    "type": "MEETING_ROOM",
                                    "capacity": 10,
                                    "pricePerHour": 50.00,
                                    "coworkingSpaceId": %d
                                }
                                """, spaceId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Meeting Room A"))
                .andExpect(jsonPath("$.pricePerHour").value(50.00))
                .andReturn();

        Long roomId = objectMapper.readTree(roomResult.getResponse().getContentAsString())
                .get("id").asLong();

        // Step 3: Create a reservation (user)
        LocalDateTime startTime = LocalDateTime.now().plusDays(1);
        LocalDateTime endTime = startTime.plusHours(2);

        MvcResult reservationResult = mockMvc.perform(post("/api/reservations")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "roomId": %d,
                                    "startTime": "%s",
                                    "endTime": "%s"
                                }
                                """, roomId, startTime.format(DateTimeFormatter.ISO_DATE_TIME),
                                endTime.format(DateTimeFormatter.ISO_DATE_TIME))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value(ReservationStatus.PENDING_PAYMENT.name()))
                .andExpect(jsonPath("$.totalPrice").value(100.00))
                .andReturn();

        Long reservationId = objectMapper.readTree(reservationResult.getResponse().getContentAsString())
                .get("id").asLong();

        // Step 4: Create payment (user)
        MvcResult paymentResult = mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "reservationId": %d,
                                    "method": "CARD"
                                }
                                """, reservationId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.amount").value(100.00))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        Long paymentId = objectMapper.readTree(paymentResult.getResponse().getContentAsString())
                .get("id").asLong();

        // Step 5: Confirm payment (admin)
        mockMvc.perform(patch(String.format("/api/payments/%d/confirm", paymentId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.id").value(paymentId));

        // Verify reservation is now CONFIRMED
        mockMvc.perform(get("/api/reservations/my")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItem(hasEntry("status", "CONFIRMED"))));
    }

    @Test
    void testRoomFiltering() throws Exception {
        // Create a space first
        MvcResult spaceResult = mockMvc.perform(post("/api/spaces")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Tech Hub",
                                    "city": "New York",
                                    "country": "USA"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        Long spaceId = objectMapper.readTree(spaceResult.getResponse().getContentAsString())
                .get("id").asLong();

        // Create multiple rooms
        mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format("""
                        {
                            "name": "Meeting Room",
                            "type": "MEETING_ROOM",
                            "capacity": 5,
                            "pricePerHour": 50,
                            "coworkingSpaceId": %d
                        }
                        """, spaceId)));

        mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format("""
                        {
                            "name": "Open Space",
                            "type": "OPEN_SPACE",
                            "capacity": 20,
                            "pricePerHour": 25,
                            "coworkingSpaceId": %d
                        }
                        """, spaceId)));

        // Test filtering by type
        mockMvc.perform(get("/api/rooms")
                        .param("type", "MEETING_ROOM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].type").value("MEETING_ROOM"));

        // Test filtering by minCapacity
        mockMvc.perform(get("/api/rooms")
                        .param("minCapacity", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].capacity").value(20));

        // Test pagination
        mockMvc.perform(get("/api/rooms")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(1))
                .andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void testErrorResponseHandling() throws Exception {
        // Test 404 - Not found
        mockMvc.perform(get("/api/rooms/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.timestamp").exists());

        // Test 400 - Validation error
        mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "",
                                    "type": "INVALID_TYPE",
                                    "capacity": -5
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors").exists());

        // Test 409 - Conflict (duplicate payment attempt)
        // First create a reservation and payment
        MvcResult spaceResult = mockMvc.perform(post("/api/spaces")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test Space",
                                    "city": "Test City",
                                    "country": "Test Country"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        Long spaceId = objectMapper.readTree(spaceResult.getResponse().getContentAsString())
                .get("id").asLong();

        MvcResult roomResult = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "name": "Test Room",
                                    "type": "MEETING_ROOM",
                                    "capacity": 10,
                                    "pricePerHour": 50,
                                    "coworkingSpaceId": %d
                                }
                                """, spaceId)))
                .andExpect(status().isCreated())
                .andReturn();

        Long roomId = objectMapper.readTree(roomResult.getResponse().getContentAsString())
                .get("id").asLong();

        LocalDateTime startTime = LocalDateTime.now().plusDays(1);
        MvcResult reservationResult = mockMvc.perform(post("/api/reservations")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "roomId": %d,
                                    "startTime": "%s",
                                    "endTime": "%s"
                                }
                                """, roomId, startTime.format(DateTimeFormatter.ISO_DATE_TIME),
                                startTime.plusHours(2).format(DateTimeFormatter.ISO_DATE_TIME))))
                .andExpect(status().isCreated())
                .andReturn();

        Long reservationId = objectMapper.readTree(reservationResult.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "reservationId": %d,
                                    "method": "CARD"
                                }
                                """, reservationId)))
                .andExpect(status().isCreated());

        // Try creating another payment for same reservation (should conflict)
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "reservationId": %d,
                                    "method": "CASH"
                                }
                                """, reservationId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void testUnauthorizedAccess() throws Exception {
        // Test without token
        mockMvc.perform(post("/api/spaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test Space",
                                    "city": "Test City",
                                    "country": "Test Country"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));

        // Test with invalid token
        mockMvc.perform(get("/api/payments")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testForbiddenAccess() throws Exception {
        // User trying to create space (admin only)
        mockMvc.perform(post("/api/spaces")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test Space",
                                    "city": "Test City",
                                    "country": "Test Country"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }
}
