package ma.ensa.immo.listing;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
/** Appel REST (via Eureka + load balancer) vers property-service. */
@FeignClient(name = "property-service")
public interface PropertyClient {
    record PropertyDto(Long id, String title, String type, String city, String district, Double surface, Integer rooms, Integer bathrooms, String imageUrl, String status) {}
    @GetMapping("/api/properties/{id}") PropertyDto get(@PathVariable("id") Long id);
}
