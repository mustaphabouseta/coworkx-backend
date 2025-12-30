package ma.coworkx.coworking.room.service;

import ma.coworkx.coworking.room.dto.CreateRoomRequest;
import ma.coworkx.coworking.room.dto.FullUpdateRoomRequest;
import ma.coworkx.coworking.room.dto.PageResponse;
import ma.coworkx.coworking.room.dto.RoomResponse;
import ma.coworkx.coworking.room.dto.UpdateRoomRequest;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface RoomService {
    RoomResponse create(CreateRoomRequest request);
    PageResponse<RoomResponse> list(Long spaceId, String type, Integer minCapacity, Pageable pageable);
    Optional<RoomResponse> getById(Long id);
    Optional<RoomResponse> fullUpdate(Long id, FullUpdateRoomRequest request);
    Optional<RoomResponse> partialUpdate(Long id, UpdateRoomRequest request);
    boolean delete(Long id);
}
