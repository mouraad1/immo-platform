package ma.ensa.immo.visit;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface VisitRepository extends JpaRepository<Visit,Long> {
    List<Visit> findByClientIdOrderByVisitDateDesc(Long clientId);
    boolean existsByListingIdAndVisitDateBetweenAndStatusNot(Long listingId, LocalDateTime from, LocalDateTime to, Visit.VisitStatus status);
}
