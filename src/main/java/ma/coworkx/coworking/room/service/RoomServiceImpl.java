package ma.coworkx.coworking.room.service;

import lombok.RequiredArgsConstructor;
import ma.coworkx.coworking.room.Room;
import ma.coworkx.coworking.room.RoomRepository;
import ma.coworkx.coworking.room.dto.CreateRoomRequest;
import ma.coworkx.coworking.room.dto.FullUpdateRoomRequest;
import ma.coworkx.coworking.room.dto.PageResponse;
import ma.coworkx.coworking.room.dto.RoomResponse;
import ma.coworkx.coworking.room.dto.UpdateRoomRequest;
import ma.coworkx.coworking.room.RoomType;
import ma.coworkx.coworking.space.CoworkingSpace;
import ma.coworkx.coworking.space.CoworkingSpaceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final CoworkingSpaceRepository spaceRepository;

    @Override
    @Transactional
    public RoomResponse create(CreateRoomRequest request) {
        CoworkingSpace space = spaceRepository.findById(request.getCoworkingSpaceId())
                .orElseThrow(() -> new IllegalArgumentException("CoworkingSpace not found"));

        Room room = Room.builder()
                .name(request.getName())
                .type(request.getType())
                .capacity(request.getCapacity())
                .pricePerHour(request.getPricePerHour())
                .coworkingSpace(space)
                .build();

        Room saved = roomRepository.save(room);

        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RoomResponse> list(Long spaceId, String type, Integer minCapacity, Pageable pageable) {
        Page<Room> page = roomRepository.filterRooms(spaceId, type, minCapacity, pageable);

        return PageResponse.<RoomResponse>builder()
                .content(page.getContent().stream().map(this::toResponse).toList())
                .currentPage(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RoomResponse> getById(Long id) {
        return roomRepository.findById(id)
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public Optional<RoomResponse> fullUpdate(Long id, FullUpdateRoomRequest request) {
        return roomRepository.findById(id)
                .map(room -> {
                    CoworkingSpace space = spaceRepository.findById(request.getCoworkingSpaceId())
                            .orElseThrow(() -> new IllegalArgumentException("CoworkingSpace not found"));

                    room.setName(request.getName());
                    room.setType(request.getType());
                    room.setCapacity(request.getCapacity());
                    room.setPricePerHour(request.getPricePerHour());
                    room.setCoworkingSpace(space);

                    Room saved = roomRepository.save(room);
                    return toResponse(saved);
                });
    }

    @Override
    @Transactional
    public Optional<RoomResponse> partialUpdate(Long id, UpdateRoomRequest request) {
        return roomRepository.findById(id)
                .map(room -> {
                    if (request.getName() != null) {
                        room.setName(request.getName());
                    }
                    if (request.getType() != null) {
                        room.setType(request.getType());
                    }
                    if (request.getCapacity() != null) {
                        room.setCapacity(request.getCapacity());
                    }
                    if (request.getPricePerHour() != null) {
                        room.setPricePerHour(request.getPricePerHour());
                    }
                    if (request.getCoworkingSpaceId() != null) {
                        CoworkingSpace space = spaceRepository.findById(request.getCoworkingSpaceId())
                                .orElseThrow(() -> new IllegalArgumentException("CoworkingSpace not found"));
                        room.setCoworkingSpace(space);
                    }

                    Room saved = roomRepository.save(room);
                    return toResponse(saved);
                });
    }

    @Override
    @Transactional
    public boolean delete(Long id) {
        if (!roomRepository.existsById(id)) {
            return false;
        }
        roomRepository.deleteById(id);
        return true;
    }

    private RoomResponse toResponse(Room room) {
        return RoomResponse.builder()
                .id(room.getId())
                .name(room.getName())
                .type(room.getType().name())
                .capacity(room.getCapacity())
                .pricePerHour(room.getPricePerHour())
                .coworkingSpaceId(room.getCoworkingSpace().getId())
                .build();
    }
}
