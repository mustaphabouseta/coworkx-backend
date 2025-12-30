package ma.coworkx.coworking.room;


import jakarta.persistence.*;
import lombok.*;
import ma.coworkx.coworking.space.CoworkingSpace;

import java.math.BigDecimal;

@Entity
@Table(name = "rooms")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    private RoomType type;

    private Integer capacity;

    @Column(name = "price_per_hour", precision = 10, scale = 2)
    private BigDecimal pricePerHour;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "coworking_space_id")
    private CoworkingSpace coworkingSpace;
}

