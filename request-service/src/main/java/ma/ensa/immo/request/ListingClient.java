package ma.ensa.immo.request;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
@FeignClient(name = "listing-service")
public interface ListingClient {
    record ListingDto(Long id, String title, String status) {}
    @GetMapping("/api/listings/{id}") ListingDto get(@PathVariable("id") Long id);
}
