package ma.ensa.immo.property;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import ma.ensa.immo.property.Enums.*;
@Entity @Data @NoArgsConstructor @AllArgsConstructor
public class Property {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @NotBlank private String title;
    @NotNull @Enumerated(EnumType.STRING) private PropertyType type;
    @NotBlank private String city;
    private String district;
    private String address;
    @NotNull @Positive private Double surface;
    private Integer rooms;
    private Integer bathrooms;
    @Column(length=2000) private String description;
    @Column(length=500) private String imageUrl;
    @Enumerated(EnumType.STRING) private PropertyStatus status = PropertyStatus.DISPONIBLE;
    @NotNull @Column(name="owner_id", nullable=false) private Long ownerId;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="owner_id", insertable=false, updatable=false) private Owner owner;
}
