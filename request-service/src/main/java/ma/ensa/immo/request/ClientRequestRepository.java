package ma.ensa.immo.request;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ClientRequestRepository extends JpaRepository<ClientRequest,Long> {
    List<ClientRequest> findByClientIdOrderByCreatedAtDesc(Long clientId);
}
