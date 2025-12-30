# Coworkx API Documentation

Complete API documentation for the Coworking Spaces Management System.

## Base URL
```
http://localhost:6237
```

## Default Users
```
Admin:  admin@coworkx.com / Admin123!
User:   user@coworkx.com  / User123!
```

---

## Authentication

All endpoints except `/api/auth/**` require JWT authentication.

### Login
```bash
curl -X POST http://localhost:6237/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@coworkx.com","password":"Admin123!"}'
```

**Response:**
```json
{
  "token": "eyJhbGciOiJIUzM4NCJ9..."
}
```

### Register
```bash
curl -X POST http://localhost:6237/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"John Doe","email":"john@example.com","password":"Password123!"}'
```

---

## Spaces API

### Create Space (ADMIN only)
```bash
curl -X POST http://localhost:6237/api/spaces \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {ADMIN_TOKEN}" \
  -d '{"name":"Tech Hub","address":"123 Main Street"}'
```

**Response:** `201 Created`
```json
{
  "id": 1,
  "name": "Tech Hub",
  "address": "123 Main Street"
}
```

### Get All Spaces (Authenticated)
```bash
curl http://localhost:6237/api/spaces \
  -H "Authorization: Bearer {TOKEN}"
```

**Response:** `200 OK`
```json
[
  {
    "id": 1,
    "name": "Tech Hub",
    "address": "123 Main Street"
  }
]
```

### Get Space by ID (Authenticated)
```bash
curl http://localhost:6237/api/spaces/1 \
  -H "Authorization: Bearer {TOKEN}"
```

### Update Space (ADMIN only)
```bash
curl -X PUT http://localhost:6237/api/spaces/1 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {ADMIN_TOKEN}" \
  -d '{"name":"Updated Hub","address":"New Address"}'
```

### Partial Update Space (ADMIN only)
```bash
curl -X PATCH http://localhost:6237/api/spaces/1 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {ADMIN_TOKEN}" \
  -d '{"name":"Updated Name Only"}'
```

### Delete Space (ADMIN only)
```bash
curl -X DELETE http://localhost:6237/api/spaces/1 \
  -H "Authorization: Bearer {ADMIN_TOKEN}"
```

**Response:** `204 No Content`

---

## Rooms API

### Create Room (ADMIN only)
```bash
curl -X POST http://localhost:6237/api/rooms \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {ADMIN_TOKEN}" \
  -d '{
    "name": "Conference Room A",
    "type": "MEETING_ROOM",
    "capacity": 10,
    "coworkingSpaceId": 1
  }'
```

**Room Types:** `OPEN_SPACE`, `PRIVATE_OFFICE`, `MEETING_ROOM`

**Response:** `201 Created`
```json
{
  "id": 1,
  "name": "Conference Room A",
  "type": "MEETING_ROOM",
  "capacity": 10,
  "coworkingSpaceId": 1
}
```

### Get All Rooms (Authenticated)
```bash
curl http://localhost:6237/api/rooms \
  -H "Authorization: Bearer {TOKEN}"
```

### Get Rooms by Space (Authenticated)
```bash
curl "http://localhost:6237/api/rooms?spaceId=1" \
  -H "Authorization: Bearer {TOKEN}"
```

### Get Room by ID (Authenticated)
```bash
curl http://localhost:6237/api/rooms/1 \
  -H "Authorization: Bearer {TOKEN}"
```

### Update Room (ADMIN only)
```bash
curl -X PUT http://localhost:6237/api/rooms/1 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {ADMIN_TOKEN}" \
  -d '{
    "name": "Updated Room",
    "type": "MEETING_ROOM",
    "capacity": 15,
    "coworkingSpaceId": 1
  }'
```

### Partial Update Room (ADMIN only)
```bash
curl -X PATCH http://localhost:6237/api/rooms/1 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {ADMIN_TOKEN}" \
  -d '{"capacity": 20}'
```

### Delete Room (ADMIN only)
```bash
curl -X DELETE http://localhost:6237/api/rooms/1 \
  -H "Authorization: Bearer {ADMIN_TOKEN}"
```

**Response:** `204 No Content`

---

## Reservations API

### Create Reservation (USER/ADMIN)
```bash
curl -X POST http://localhost:6237/api/reservations \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {TOKEN}" \
  -d '{
    "roomId": 1,
    "startTime": "2025-12-26T14:00:00",
    "endTime": "2025-12-26T16:00:00"
  }'
```

**Response:** `200 OK`
```json
{
  "id": 1,
  "roomId": 1,
  "userId": 2,
  "startTime": "2025-12-26T14:00:00",
  "endTime": "2025-12-26T16:00:00",
  "status": "PENDING_PAYMENT",
  "totalPrice": 0.00
}
```

**Reservation Statuses:** `PENDING_PAYMENT`, `CONFIRMED`, `CANCELLED`

### Get My Reservations (USER/ADMIN)
```bash
curl http://localhost:6237/api/reservations/my \
  -H "Authorization: Bearer {TOKEN}"
```

**Response:** `200 OK`
```json
[
  {
    "id": 1,
    "roomId": 1,
    "userId": 2,
    "startTime": "2025-12-26T14:00:00",
    "endTime": "2025-12-26T16:00:00",
    "status": "PENDING_PAYMENT",
    "totalPrice": 0.00
  }
]
```

### Get All Reservations (ADMIN only)
```bash
curl http://localhost:6237/api/reservations \
  -H "Authorization: Bearer {ADMIN_TOKEN}"
```

### Cancel Reservation (USER/ADMIN)
```bash
curl -X PATCH http://localhost:6237/api/reservations/1/cancel \
  -H "Authorization: Bearer {TOKEN}"
```

**Response:** `200 OK`
```json
{
  "id": 1,
  "roomId": 1,
  "userId": 2,
  "startTime": "2025-12-26T14:00:00",
  "endTime": "2025-12-26T16:00:00",
  "status": "CANCELLED",
  "totalPrice": 0.00
}
```

---

## Error Responses

### 400 Bad Request
```json
{
  "timestamp": "2025-12-26T14:00:00",
  "status": 400,
  "error": "Validation Failed",
  "errors": {
    "name": "Room name is required"
  }
}
```

### 401 Unauthorized
```json
{
  "timestamp": "2025-12-26T14:00:00",
  "status": 401,
  "error": "Unauthorized",
  "message": "Invalid or expired token"
}
```

### 403 Forbidden
```json
{
  "timestamp": "2025-12-26T14:00:00",
  "status": 403,
  "error": "Forbidden",
  "message": "You don't have permission to access this resource"
}
```

### 404 Not Found
```json
{
  "timestamp": "2025-12-26T14:00:00",
  "status": 404,
  "error": "Not Found",
  "message": "Room not found with id: 999"
}
```

---

## Security Rules Summary

| Endpoint | GET | POST | PUT | PATCH | DELETE |
|----------|-----|------|-----|-------|--------|
| `/api/auth/**` | Public | Public | - | - | - |
| `/api/spaces/**` | Auth | Admin | Admin | Admin | Admin |
| `/api/rooms/**` | Auth | Admin | Admin | Admin | Admin |
| `/api/reservations` | Admin | Auth | - | Auth | - |
| `/api/reservations/my` | Auth | - | - | - | - |
| `/api/reservations/{id}/cancel` | - | - | - | Auth | - |

---

## Database Schema

### users
- id (PK)
- name
- email (unique)
- password
- role (ROLE_USER, ROLE_ADMIN)

### coworking_spaces
- id (PK)
- name
- address

### rooms
- id (PK)
- name
- type (OPEN_SPACE, PRIVATE_OFFICE, MEETING_ROOM)
- capacity
- coworking_space_id (FK)

### reservations
- id (PK)
- room_id (FK)
- user_id (FK)
- start_time
- end_time
- status (PENDING_PAYMENT, CONFIRMED, CANCELLED)
- total_price
