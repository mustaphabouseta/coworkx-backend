# Payment Module - API Documentation & Postman Collection

## Base URL
```
http://dev.openvibe.cloud:PORT_1/api/payments
```

## Authentication
All endpoints require a valid JWT token in the Authorization header:
```
Authorization: Bearer <your-jwt-token>
```

---

## API Endpoints

### 1. Create Payment
**POST** `/api/payments`

Creates a new payment for a reservation. The amount is calculated automatically based on reservation duration and room price.

**Permissions:** `USER`, `ADMIN`

**Request Body:**
```json
{
  "reservationId": 1,
  "method": "CARD"
}
```

**Payment Methods:**
- `CARD` - Credit/Debit card
- `CASH` - Cash payment
- `TRANSFER` - Bank transfer

**Success Response:** `201 Created`
```json
{
  "id": 1,
  "amount": 100.00,
  "method": "CARD",
  "status": "PENDING",
  "createdAt": "2025-12-26T10:30:00",
  "reservationId": 1,
  "userId": 2
}
```

**Error Responses:**
- `400 Bad Request` - Reservation not found, invalid status
- `409 Conflict` - Payment already exists for reservation

---

### 2. Confirm Payment
**PATCH** `/api/payments/{id}/confirm`

Marks payment as PAID and automatically confirms the reservation.

**Permissions:** `USER`, `ADMIN`

**URL Parameters:**
- `id` (path) - Payment ID

**Success Response:** `200 OK`
```json
{
  "id": 1,
  "amount": 100.00,
  "method": "CARD",
  "status": "PAID",
  "createdAt": "2025-12-26T10:30:00",
  "reservationId": 1,
  "userId": 2
}
```

**Side Effect:** Reservation status changes to `CONFIRMED`

**Error Responses:**
- `400 Bad Request` - Payment already PAID or FAILED
- `404 Not Found` - Payment not found

---

### 3. Fail Payment
**PATCH** `/api/payments/{id}/fail`

Marks payment as FAILED. Reservation stays in `PENDING_PAYMENT` status.

**Permissions:** `USER`, `ADMIN`

**URL Parameters:**
- `id` (path) - Payment ID

**Success Response:** `200 OK`
```json
{
  "id": 1,
  "amount": 100.00,
  "method": "CARD",
  "status": "FAILED",
  "createdAt": "2025-12-26T10:30:00",
  "reservationId": 1,
  "userId": 2
}
```

**Note:** Reservation remains in `PENDING_PAYMENT` status, allowing retry with new payment.

**Error Responses:**
- `400 Bad Request` - Cannot fail a PAID payment

---

### 4. Get My Payments
**GET** `/api/payments/my`

Returns all payments for the current user, ordered by creation date (newest first).

**Permissions:** `USER`, `ADMIN`

**Success Response:** `200 OK`
```json
[
  {
    "id": 3,
    "amount": 75.50,
    "method": "TRANSFER",
    "status": "PAID",
    "createdAt": "2025-12-26T14:20:00",
    "reservationId": 5,
    "userId": 2
  },
  {
    "id": 1,
    "amount": 100.00,
    "method": "CARD",
    "status": "PENDING",
    "createdAt": "2025-12-26T10:30:00",
    "reservationId": 1,
    "userId": 2
  }
]
```

---

### 5. Get All Payments (Admin)
**GET** `/api/payments`

Returns all payments in the system (admin only).

**Permissions:** `ADMIN` only

**Success Response:** `200 OK`
```json
[
  {
    "id": 1,
    "amount": 100.00,
    "method": "CARD",
    "status": "PAID",
    "createdAt": "2025-12-26T10:30:00",
    "reservationId": 1,
    "userId": 2
  },
  {
    "id": 2,
    "amount": 50.00,
    "method": "CASH",
    "status": "PENDING",
    "createdAt": "2025-12-26T11:00:00",
    "reservationId": 3,
    "userId": 5
  }
]
```

---

### 6. Get Payment by ID
**GET** `/api/payments/{id}`

Returns details of a specific payment.

**Permissions:** `USER`, `ADMIN`

**URL Parameters:**
- `id` (path) - Payment ID

**Success Response:** `200 OK`
```json
{
  "id": 1,
  "amount": 100.00,
  "method": "CARD",
  "status": "PAID",
  "createdAt": "2025-12-26T10:30:00",
  "reservationId": 1,
  "userId": 2
}
```

---

## Complete Workflow Example

### Step 1: Login to get JWT token
**POST** `/api/auth/login`
```json
{
  "email": "user@example.com",
  "password": "password123"
}
```

Response:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

### Step 2: Create a reservation
**POST** `/api/reservations`
```json
{
  "roomId": 1,
  "startTime": "2025-12-27T10:00:00",
  "endTime": "2025-12-27T12:00:00"
}
```

Response:
```json
{
  "id": 10,
  "roomId": 1,
  "userId": 2,
  "startTime": "2025-12-27T10:00:00",
  "endTime": "2025-12-27T12:00:00",
  "status": "PENDING_PAYMENT",
  "totalPrice": 100.00
}
```

### Step 3: Create payment for reservation
**POST** `/api/payments`
```json
{
  "reservationId": 10,
  "method": "CARD"
}
```

Response:
```json
{
  "id": 20,
  "amount": 100.00,
  "method": "CARD",
  "status": "PENDING",
  "createdAt": "2025-12-26T15:00:00",
  "reservationId": 10,
  "userId": 2
}
```

### Step 4: Confirm payment
**PATCH** `/api/payments/20/confirm`

Response:
```json
{
  "id": 20,
  "amount": 100.00,
  "method": "CARD",
  "status": "PAID",
  "createdAt": "2025-12-26T15:00:00",
  "reservationId": 10,
  "userId": 2
}
```

**Result:** Reservation status automatically changes to `CONFIRMED`

---

## Payment Amount Calculation

The payment amount is calculated automatically based on:

```
amount = duration_in_hours × room.pricePerHour
```

### Duration Calculation Rules:
1. **Full hours:** Calculated as-is
2. **Partial hours:** Rounded up to the nearest **15 minutes** (0.25 hours)

### Examples:

| Duration | Calculated Hours | Rate | Amount |
|----------|-----------------|------|--------|
| 2h 0m | 2.0 | $50/h | $100.00 |
| 2h 15m | 2.25 | $50/h | $112.50 |
| 2h 30m | 2.5 | $50/h | $125.00 |
| 2h 7m | 2.25 (rounded up) | $50/h | $112.50 |
| 1h 50m | 2.0 (rounded up) | $40/h | $80.00 |

---

## Error Response Format

All errors follow this consistent format:

```json
{
  "timestamp": "2025-12-26T10:30:00.123",
  "status": 400,
  "error": "Bad Request",
  "message": "Payment already exists for reservation: 10",
  "path": "/api/payments"
}
```

---

## State Transition Diagram

```
Reservation Lifecycle:
PENDING_PAYMENT → [create payment] → PENDING_PAYMENT
                              ↓
                         [confirm payment]
                              ↓
                        CONFIRMED

Payment Lifecycle:
PENDING → [confirm] → PAID
   ↓
   +--→ [fail] → FAILED (reservation stays PENDING_PAYMENT)
```

---

## Postman Collection Import

Copy the following JSON to import as a Postman collection:

```json
{
  "info": {
    "name": "Coworkx Payment API",
    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
  },
  "auth": {
    "type": "bearer",
    "bearer": [
      {
        "key": "token",
        "value": "{{jwt_token}}",
        "type": "string"
      }
    ]
  },
  "variable": [
    {
      "key": "base_url",
      "value": "http://dev.openvibe.cloud:6237/api"
    }
  ],
  "item": [
    {
      "name": "Create Payment",
      "request": {
        "method": "POST",
        "header": [],
        "body": {
          "mode": "raw",
          "raw": "{\n  \"reservationId\": 1,\n  \"method\": \"CARD\"\n}",
          "options": {
            "raw": {
              "language": "json"
            }
          }
        },
        "url": {
          "raw": "{{base_url}}/payments",
          "host": ["{{base_url}}"],
          "path": ["payments"]
        }
      }
    },
    {
      "name": "Confirm Payment",
      "request": {
        "method": "PATCH",
        "header": [],
        "url": {
          "raw": "{{base_url}}/payments/:id/confirm",
          "host": ["{{base_url}}"],
          "path": ["payments", ":id", "confirm"],
          "variable": [
            {
              "key": "id",
              "value": "1"
            }
          ]
        }
      }
    },
    {
      "name": "Fail Payment",
      "request": {
        "method": "PATCH",
        "header": [],
        "url": {
          "raw": "{{base_url}}/payments/:id/fail",
          "host": ["{{base_url}}"],
          "path": ["payments", ":id", "fail"],
          "variable": [
            {
              "key": "id",
              "value": "1"
            }
          ]
        }
      }
    },
    {
      "name": "Get My Payments",
      "request": {
        "method": "GET",
        "header": [],
        "url": {
          "raw": "{{base_url}}/payments/my",
          "host": ["{{base_url}}"],
          "path": ["payments", "my"]
        }
      }
    },
    {
      "name": "Get All Payments (Admin)",
      "request": {
        "method": "GET",
        "header": [],
        "url": {
          "raw": "{{base_url}}/payments",
          "host": ["{{base_url}}"],
          "path": ["payments"]
        }
      }
    }
  ]
}
```

---

## Business Rules

1. **One Payment Per Reservation**: Each reservation can have only one payment
2. **Payment Status Flow**: PENDING → PAID or FAILED (cannot transition back)
3. **Reservation Status Flow**:
   - PENDING_PAYMENT + PAID payment → CONFIRMED
   - PENDING_PAYMENT + FAILED payment → stays PENDING_PAYMENT (retry allowed)
4. **Amount Calculation**: Always matches the reservation's totalPrice
5. **Authorization**: Users can only manage their own payments; admins can manage all
