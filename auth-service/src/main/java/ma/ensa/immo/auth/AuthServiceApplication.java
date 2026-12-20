package ma.ensa.immo.auth;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
@SpringBootApplication
public class AuthServiceApplication {
    public static void main(String[] a){ SpringApplication.run(AuthServiceApplication.class,a); }
    @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }
}
