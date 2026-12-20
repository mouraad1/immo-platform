package ma.ensa.immo.property;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestController @RequestMapping("/api/owners") @RequiredArgsConstructor
public class OwnerController {
    private final OwnerRepository repo; private final PropertyRepository props;
    @GetMapping public List<Owner> all(){ return repo.findAll(); }
    @GetMapping("/{id}") public Owner get(@PathVariable("id") Long id){ return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propriétaire introuvable")); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Owner create(@Valid @RequestBody Owner o){ o.setId(null); return repo.save(o); }
    @PutMapping("/{id}") public Owner update(@PathVariable("id") Long id, @Valid @RequestBody Owner o){ get(id); o.setId(id); return repo.save(o); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id){
        get(id);
        if (props.existsByOwnerId(id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce propriétaire possède encore des biens");
        repo.deleteById(id);
    }
}
