package ma.ensa.immo.visit;
import feign.FeignException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.ensa.immo.visit.ListingClient.ListingDto;
import ma.ensa.immo.visit.Visit.VisitStatus;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api/visits") @RequiredArgsConstructor
public class VisitController {
    private final VisitRepository repo; private final ListingClient listings;
    record VisitReq(@NotNull Long listingId, @NotNull @Future LocalDateTime visitDate, String clientName, String clientPhone, String notes) {}
    private static boolean staff(String r){ return "ADMIN".equals(r) || "AGENT".equals(r); }
    private Visit find(Long id){ return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Visite introuvable")); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Visit create(@Valid @RequestBody VisitReq r, @RequestHeader("X-User-Id") Long uid) {
        ListingDto l;
        try { l = listings.get(r.listingId()); } catch (FeignException.NotFound e) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Annonce introuvable"); }
        if ("ARCHIVEE".equals(l.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette annonce n'est plus disponible");
        // un créneau = 1 heure : pas de chevauchement sur la même annonce
        if (repo.existsByListingIdAndVisitDateBetweenAndStatusNot(r.listingId(), r.visitDate().minusMinutes(59), r.visitDate().plusMinutes(59), VisitStatus.ANNULEE))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce créneau est déjà réservé, choisissez un autre horaire");
        return repo.save(Visit.builder().listingId(l.id()).listingTitle(l.title()).clientId(uid).clientName(r.clientName()).clientPhone(r.clientPhone())
            .visitDate(r.visitDate()).notes(r.notes()).status(VisitStatus.EN_ATTENTE).build());
    }

    @GetMapping
    public List<Visit> list(@RequestHeader("X-User-Id") Long uid, @RequestHeader("X-User-Role") String role,
            @RequestParam(name="status", required=false) VisitStatus status, @RequestParam(name="listingId", required=false) Long listingId) {
        List<Visit> all = staff(role) ? repo.findAll(Sort.by(Sort.Direction.DESC, "visitDate")) : repo.findByClientIdOrderByVisitDateDesc(uid);
        return all.stream().filter(v -> status == null || v.getStatus() == status).filter(v -> listingId == null || listingId.equals(v.getListingId())).toList();
    }

    @PatchMapping("/{id}/status") public Visit status(@PathVariable("id") Long id, @RequestParam("value") VisitStatus value){ Visit v = find(id); v.setStatus(value); return repo.save(v); }

    @PatchMapping("/{id}/cancel")
    public Visit cancel(@PathVariable("id") Long id, @RequestHeader("X-User-Id") Long uid, @RequestHeader("X-User-Role") String role) {
        Visit v = find(id);
        if (!staff(role) && !uid.equals(v.getClientId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette visite ne vous appartient pas");
        v.setStatus(VisitStatus.ANNULEE); return repo.save(v);
    }
}
