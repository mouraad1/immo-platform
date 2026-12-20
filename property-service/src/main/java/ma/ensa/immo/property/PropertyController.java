package ma.ensa.immo.property;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.ensa.immo.property.Enums.PropertyStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestController @RequestMapping("/api/properties") @RequiredArgsConstructor
public class PropertyController {
    private final PropertyRepository repo; private final OwnerRepository owners;
    @GetMapping public List<Property> all(@RequestParam(name="ownerId", required=false) Long ownerId){ return ownerId == null ? repo.findAll() : repo.findByOwnerId(ownerId); }
    @GetMapping("/{id}") public Property get(@PathVariable("id") Long id){ return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bien introuvable")); }
    private void checkOwner(Property p){ if (!owners.existsById(p.getOwnerId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Propriétaire inexistant"); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Property create(@Valid @RequestBody Property p){ checkOwner(p); p.setId(null); return get(repo.save(p).getId()); }
    @PutMapping("/{id}") public Property update(@PathVariable("id") Long id, @Valid @RequestBody Property p){ get(id); checkOwner(p); p.setId(id); repo.save(p); return get(id); }
    @PatchMapping("/{id}/status") public Property status(@PathVariable("id") Long id, @RequestParam("value") PropertyStatus v){ Property p = get(id); p.setStatus(v); repo.save(p); return get(id); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable("id") Long id){ get(id); repo.deleteById(id); }
}
