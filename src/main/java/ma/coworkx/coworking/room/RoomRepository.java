package ma.coworkx.coworking.room;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    Page<Room> findByCoworkingSpaceId(Long coworkingSpaceId, Pageable pageable);

    @Query("SELECT r FROM Room r WHERE " +
           "(:spaceId IS NULL OR r.coworkingSpace.id = :spaceId) AND " +
           "(:type IS NULL OR r.type = :type) AND " +
           "(:minCapacity IS NULL OR r.capacity >= :minCapacity)")
    Page<Room> filterRooms(@Param("spaceId") Long spaceId,
                          @Param("type") String type,
                          @Param("minCapacity") Integer minCapacity,
                          Pageable pageable);
}
