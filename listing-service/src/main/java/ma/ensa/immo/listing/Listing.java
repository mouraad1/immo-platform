package ma.ensa.immo.listing;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.*;
@Entity @Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Listing {
    public enum TransactionType { VENTE, LOCATION }
    public enum ListingStatus { ACTIVE, ARCHIVEE }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    private Long propertyId;
    private String title;
    @Enumerated(EnumType.STRING) private TransactionType transactionType;
    private Double price;
    @Column(length=2000) private String description;
    @Enumerated(EnumType.STRING) private ListingStatus status;
    private LocalDateTime publishedAt;
    private Long agentId;
    // copie (snapshot) des infos du bien récupérées auprès de property-service
    private String city; private String district; private String propertyType;
    private Double surface; private Integer rooms; private Integer bathrooms;
    @Column(length=500) private String imageUrl;
    /** Photos ajoutées manuellement (URLs /api/listings/files/...). La première sert de couverture. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "listing_images", joinColumns = @JoinColumn(name = "listing_id"))
    @Column(name = "url", length = 500)
    @Builder.Default
    private List<String> images = new ArrayList<>();
    @PrePersist void onCreate(){ publishedAt = LocalDateTime.now(); }
}
