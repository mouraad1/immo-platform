package ma.ensa.immo.request;
import feign.FeignException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.ensa.immo.request.ClientRequest.*;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api/requests") @RequiredArgsConstructor
public class ClientRequestController {
    private final ClientRequestRepository repo; private final ListingClient listings;
    record RequestReq(Long listingId, @NotNull RequestType type, @NotBlank String name, @NotBlank @Email String email, String phone, @NotBlank String message) {}
    record RequestUpd(RequestStatus status, String agentNote) {}

    /** Public : un visiteur peut envoyer une demande ; si connecté, elle est rattachée à son compte. */
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ClientRequest create(@Valid @RequestBody RequestReq r, @RequestHeader(name="X-User-Id", required=false) Long uid) {
        String title = null;
        if (r.listingId() != null) {
            try { title = listings.get(r.listingId()).title(); } catch (FeignException.NotFound e) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Annonce introuvable"); }
        }
        return repo.save(ClientRequest.builder().listingId(r.listingId()).listingTitle(title).clientId(uid).name(r.name()).email(r.email()).phone(r.phone())
            .type(r.type()).message(r.message()).status(RequestStatus.NOUVELLE).build());
    }

    @GetMapping
    public List<ClientRequest> all(@RequestParam(name="status", required=false) RequestStatus status, @RequestParam(name="type", required=false) RequestType type) {
        return repo.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
            .filter(x -> status == null || x.getStatus() == status).filter(x -> type == null || x.getType() == type).toList();
    }

    @GetMapping("/mine") public List<ClientRequest> mine(@RequestHeader("X-User-Id") Long uid){ return repo.findByClientIdOrderByCreatedAtDesc(uid); }

    /** Un client ne peut supprimer que ses propres demandes. */
    @DeleteMapping("/mine/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMine(@PathVariable("id") Long id, @RequestHeader("X-User-Id") Long uid) {
        ClientRequest c = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
        if (!uid.equals(c.getClientId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette demande ne vous appartient pas");
        repo.delete(c);
    }

    @PatchMapping("/{id}")
    public ClientRequest update(@PathVariable("id") Long id, @RequestBody RequestUpd u) {
        ClientRequest c = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
        if (u.status() != null) c.setStatus(u.status());
        if (u.agentNote() != null) c.setAgentNote(u.agentNote());
        return repo.save(c);
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable("id") Long id){ repo.deleteById(id); }
}
