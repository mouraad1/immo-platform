package ma.ensa.immo.auth;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="users") @Data @NoArgsConstructor @AllArgsConstructor @Builder
public class User {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    private String fullName;
    @Column(unique=true, nullable=false) private String email;
    @JsonIgnore private String password;
    private String phone;
    @Enumerated(EnumType.STRING) private Role role;
}
