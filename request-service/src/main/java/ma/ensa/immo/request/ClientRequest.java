package ma.ensa.immo.request;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
@Entity @Table(name="client_requests") @Data @NoArgsConstructor @AllArgsConstructor @Builder
public class ClientRequest {
    public enum RequestType { INFORMATION, VISITE, OFFRE, RECHERCHE }
    public enum RequestStatus { NOUVELLE, EN_COURS, TRAITEE, CLOTUREE }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    private Long listingId;
    private String listingTitle;
    private Long clientId;
    private String name; private String email; private String phone;
    @Enumerated(EnumType.STRING) private RequestType type;
    @Column(length=2000) private String message;
    @Enumerated(EnumType.STRING) private RequestStatus status;
    @Column(length=1000) private String agentNote;
    private LocalDateTime createdAt; private LocalDateTime updatedAt;
    @PrePersist void onCreate(){ createdAt = updatedAt = LocalDateTime.now(); }
    @PreUpdate void onUpdate(){ updatedAt = LocalDateTime.now(); }
}
