package ma.coworkx.coworking.space;


import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "coworking_spaces")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class CoworkingSpace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String address;
}

