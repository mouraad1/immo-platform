package ma.ensa.immo.auth;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
    private final UserRepository repo; private final JwtService jwt; private final PasswordEncoder enc;

    record UserReq(@NotBlank String fullName, @NotBlank @Email String email, @NotBlank @Size(min=6) String password, String phone, Role role) {}
    record LoginReq(@NotBlank String email, @NotBlank String password) {}
    record AuthRes(String token, User user) {}

    private User create(UserReq r, Role role){
        String email = r.email().trim().toLowerCase();
        if (repo.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        return repo.save(User.builder().fullName(r.fullName()).email(email).phone(r.phone()).password(enc.encode(r.password())).role(role).build());
    }

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public AuthRes register(@Valid @RequestBody UserReq r){ User u = create(r, Role.CLIENT); return new AuthRes(jwt.generate(u), u); }

    @PostMapping("/login")
    public AuthRes login(@Valid @RequestBody LoginReq r){
        User u = repo.findByEmail(r.email().trim().toLowerCase()).filter(x -> enc.matches(r.password(), x.getPassword()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect"));
        return new AuthRes(jwt.generate(u), u);
    }

    @GetMapping("/me")
    public User me(@RequestHeader("X-User-Id") Long id){ return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable")); }

    // --- réservé ADMIN (contrôlé par la gateway) ---
    @GetMapping("/users") public List<User> users(){ return repo.findAll(); }
    @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED)
    public User createUser(@Valid @RequestBody UserReq r){ return create(r, r.role() == null ? Role.AGENT : r.role()); }
    @DeleteMapping("/users/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id){ repo.deleteById(id); }
}
