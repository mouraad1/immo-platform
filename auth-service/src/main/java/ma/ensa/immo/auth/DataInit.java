package ma.ensa.immo.auth;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
/** Comptes de démonstration. */
@Component @RequiredArgsConstructor
public class DataInit implements CommandLineRunner {
    private final UserRepository repo; private final PasswordEncoder enc;
    @Override public void run(String... a){
        seed("Administrateur","admin@immo.ma","admin123",Role.ADMIN);
        seed("Ahmed Agent","agent@immo.ma","agent123",Role.AGENT);
        seed("Youssef Client","client@immo.ma","client123",Role.CLIENT);
    }
    private void seed(String n,String e,String p,Role r){
        if(!repo.existsByEmail(e)) repo.save(User.builder().fullName(n).email(e).password(enc.encode(p)).phone("0600000000").role(r).build());
    }
}
