package ma.coworkx.coworking.room;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.coworkx.coworking.room.dto.CreateRoomRequest;
import ma.coworkx.coworking.room.dto.FullUpdateRoomRequest;
import ma.coworkx.coworking.room.dto.RoomResponse;
import ma.coworkx.coworking.room.dto.UpdateRoomRequest;
import ma.coworkx.coworking.room.service.RoomService;
import ma.coworkx.coworking.room.dto.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RoomResponse> create(@Valid @RequestBody CreateRoomRequest request) {
        RoomResponse room = roomService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(room);
    }

    @GetMapping
    public ResponseEntity<PageResponse<RoomResponse>> list(
            @RequestParam(required = false) Long spaceId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer minCapacity,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(roomService.list(spaceId, type, minCapacity, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoomResponse> getById(@PathVariable Long id) {
        return roomService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RoomResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody FullUpdateRoomRequest request) {
        return roomService.fullUpdate(id, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RoomResponse> partialUpdate(
            @PathVariable Long id,
            @RequestBody UpdateRoomRequest request) {
        return roomService.partialUpdate(id, request)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (roomService.delete(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
