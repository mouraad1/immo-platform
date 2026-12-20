package ma.ensa.immo.visit;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
@Entity @Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Visit {
    public enum VisitStatus { EN_ATTENTE, CONFIRMEE, ANNULEE, EFFECTUEE }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    private Long listingId;
    private String listingTitle;
    private Long clientId;
    private String clientName;
    private String clientPhone;
    private LocalDateTime visitDate;
    @Enumerated(EnumType.STRING) private VisitStatus status;
    @Column(length=1000) private String notes;
    private LocalDateTime createdAt;
    @PrePersist void onCreate(){ createdAt = LocalDateTime.now(); }
}
