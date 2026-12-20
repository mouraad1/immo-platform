package ma.ensa.immo.listing;
import feign.FeignException;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import ma.ensa.immo.listing.Listing.*;
import ma.ensa.immo.listing.PropertyClient.PropertyDto;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api/listings") @RequiredArgsConstructor
public class ListingController {
    private final ListingRepository repo; private final PropertyClient props; private final ImageStorage storage;

    record ListingReq(@NotNull Long propertyId, @NotNull TransactionType transactionType, @NotNull @Positive Double price, String title, String description) {}
    record ListingUpd(@NotNull TransactionType transactionType, @NotNull @Positive Double price, String title, String description, String imageUrl) {}

    private static boolean staff(String r){ return "ADMIN".equals(r) || "AGENT".equals(r); }
    private static boolean has(String s){ return s != null && !s.isBlank(); }

    /** Recherche multicritères. Le public ne voit que les annonces ACTIVE ; le personnel peut passer all=true. */
    @GetMapping
    public List<Listing> search(@RequestParam(name="city", required=false) String city, @RequestParam(name="type", required=false) String type,
            @RequestParam(name="transaction", required=false) TransactionType transaction, @RequestParam(name="minPrice", required=false) Double minPrice,
            @RequestParam(name="maxPrice", required=false) Double maxPrice, @RequestParam(name="minRooms", required=false) Integer minRooms,
            @RequestParam(name="minSurface", required=false) Double minSurface, @RequestParam(name="q", required=false) String q,
            @RequestParam(name="all", defaultValue="false") boolean all, @RequestHeader(name="X-User-Role", required=false) String role) {
        Specification<Listing> sp = (root, cq, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (!(all && staff(role))) p.add(cb.equal(root.get("status"), ListingStatus.ACTIVE));
            if (has(city)) p.add(cb.like(cb.lower(root.<String>get("city")), "%" + city.trim().toLowerCase() + "%"));
            if (has(type)) p.add(cb.equal(root.get("propertyType"), type));
            if (transaction != null) p.add(cb.equal(root.get("transactionType"), transaction));
            if (minPrice != null) p.add(cb.greaterThanOrEqualTo(root.<Double>get("price"), minPrice));
            if (maxPrice != null) p.add(cb.lessThanOrEqualTo(root.<Double>get("price"), maxPrice));
            if (minRooms != null) p.add(cb.greaterThanOrEqualTo(root.<Integer>get("rooms"), minRooms));
            if (minSurface != null) p.add(cb.greaterThanOrEqualTo(root.<Double>get("surface"), minSurface));
            if (has(q)) { String k = "%" + q.trim().toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.<String>get("title")), k), cb.like(cb.lower(root.<String>get("district")), k), cb.like(cb.lower(root.<String>get("description")), k))); }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return repo.findAll(sp, Sort.by(Sort.Direction.DESC, "publishedAt"));
    }

    @GetMapping("/{id}") public Listing get(@PathVariable("id") Long id){ return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Annonce introuvable")); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Listing create(@Valid @RequestBody ListingReq r, @RequestHeader(name="X-User-Id", required=false) Long uid) {
        PropertyDto p;
        try { p = props.get(r.propertyId()); } catch (FeignException.NotFound e) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bien introuvable"); }
        if (repo.existsByPropertyIdAndTransactionTypeAndStatus(r.propertyId(), r.transactionType(), ListingStatus.ACTIVE))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Une annonce active existe déjà pour ce bien");
        return repo.save(Listing.builder().propertyId(p.id()).title(has(r.title()) ? r.title() : p.title()).transactionType(r.transactionType())
            .price(r.price()).description(r.description()).status(ListingStatus.ACTIVE).agentId(uid)
            .city(p.city()).district(p.district()).propertyType(p.type()).surface(p.surface()).rooms(p.rooms()).bathrooms(p.bathrooms()).imageUrl(p.imageUrl()).build());
    }

    @PutMapping("/{id}")
    public Listing update(@PathVariable("id") Long id, @Valid @RequestBody ListingUpd r) {
        Listing l = get(id);
        l.setTransactionType(r.transactionType()); l.setPrice(r.price()); l.setDescription(r.description());
        if (has(r.title())) l.setTitle(r.title());
        if (has(r.imageUrl())) l.setImageUrl(r.imageUrl());
        return repo.save(l);
    }

    @PatchMapping("/{id}/status") public Listing status(@PathVariable("id") Long id, @RequestParam("value") ListingStatus v){ Listing l = get(id); l.setStatus(v); return repo.save(l); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id){ Listing l = get(id); l.getImages().forEach(u -> storage.delete(fileName(u))); repo.deleteById(id); }

    // ---------- photos de l'annonce (plusieurs possibles, ajoutées à la création ou plus tard) ----------
    private static String fileName(String url){ return url.substring(url.lastIndexOf('/') + 1); }

    @PostMapping(path = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Listing addImages(@PathVariable("id") Long id, @RequestParam("files") List<MultipartFile> files) {
        Listing l = get(id);
        List<MultipartFile> ok = files.stream().filter(f -> !f.isEmpty()).toList();
        if (l.getImages().size() + ok.size() > 12) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "12 photos maximum par annonce");
        ok.forEach(f -> l.getImages().add("/api/listings/files/" + storage.save(f)));
        return repo.save(l);
    }

    @DeleteMapping("/{id}/images")
    public Listing removeImage(@PathVariable("id") Long id, @RequestParam("url") String url) {
        Listing l = get(id);
        if (l.getImages().remove(url)) { storage.delete(fileName(url)); repo.save(l); }
        return l;
    }

    @GetMapping("/files/{name}")
    public ResponseEntity<Resource> file(@PathVariable("name") String name) {
        Path p = storage.find(name).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Image introuvable"));
        String n = name.toLowerCase();
        MediaType mt = n.endsWith(".png") ? MediaType.IMAGE_PNG : n.endsWith(".gif") ? MediaType.IMAGE_GIF : n.endsWith(".webp") ? MediaType.parseMediaType("image/webp") : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS)).contentType(mt).body(new FileSystemResource(p));
    }
}
