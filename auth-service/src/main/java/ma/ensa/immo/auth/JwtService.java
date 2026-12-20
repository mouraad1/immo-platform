package ma.ensa.immo.auth;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
@Component
public class JwtService {
    private final SecretKey key;
    public JwtService(@Value("${app.jwt-secret}") String s){ key = Keys.hmacShaKeyFor(s.getBytes(StandardCharsets.UTF_8)); }
    public String generate(User u){
        return Jwts.builder().subject(String.valueOf(u.getId())).claim("role", u.getRole().name())
            .issuedAt(new Date()).expiration(new Date(System.currentTimeMillis()+24L*3600*1000)).signWith(key).compact();
    }
}
