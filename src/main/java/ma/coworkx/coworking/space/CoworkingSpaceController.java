package ma.coworkx.coworking.space;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.coworkx.coworking.space.dto.CreateSpaceRequest;
import ma.coworkx.coworking.space.dto.SpaceResponse;
import ma.coworkx.coworking.space.dto.UpdateSpaceRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/spaces")
@RequiredArgsConstructor
public class CoworkingSpaceController {

    private final CoworkingSpaceRepository spaceRepository;

    @PostMapping
    public ResponseEntity<SpaceResponse> create(@Valid @RequestBody CreateSpaceRequest request) {
        CoworkingSpace space = CoworkingSpace.builder()
                .name(request.getName())
                .address(request.getAddress())
                .build();

        CoworkingSpace saved = spaceRepository.save(space);

        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
    }

    @GetMapping
    public ResponseEntity<List<SpaceResponse>> list() {
        List<SpaceResponse> spaces = spaceRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(spaces);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SpaceResponse> getById(@PathVariable Long id) {
        return spaceRepository.findById(id)
                .map(space -> ResponseEntity.ok(toResponse(space)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<SpaceResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSpaceRequest request) {

        return spaceRepository.findById(id)
                .map(space -> {
                    space.setName(request.getName());
                    space.setAddress(request.getAddress());
                    CoworkingSpace updated = spaceRepository.save(space);
                    return ResponseEntity.ok(toResponse(updated));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}")
    public ResponseEntity<SpaceResponse> partialUpdate(
            @PathVariable Long id,
            @RequestBody UpdateSpaceRequest request) {

        return spaceRepository.findById(id)
                .map(space -> {
                    if (request.getName() != null) {
                        space.setName(request.getName());
                    }
                    if (request.getAddress() != null) {
                        space.setAddress(request.getAddress());
                    }
                    CoworkingSpace updated = spaceRepository.save(space);
                    return ResponseEntity.ok(toResponse(updated));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!spaceRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        // Check if space has rooms
        // Note: You may want to add cascade delete or prevent deletion if rooms exist
        spaceRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private SpaceResponse toResponse(CoworkingSpace space) {
        return SpaceResponse.builder()
                .id(space.getId())
                .name(space.getName())
                .address(space.getAddress())
                .build();
    }
}
