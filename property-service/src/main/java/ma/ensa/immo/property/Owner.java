package ma.ensa.immo.property;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
@Entity @Data @NoArgsConstructor @AllArgsConstructor
public class Owner {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @NotBlank private String fullName;
    @NotBlank private String phone;
    private String email;
    private String cin;
    private String address;
}
