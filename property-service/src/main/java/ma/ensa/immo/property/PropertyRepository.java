package ma.ensa.immo.property;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PropertyRepository extends JpaRepository<Property,Long> {
    List<Property> findByOwnerId(Long ownerId);
    boolean existsByOwnerId(Long ownerId);
}
