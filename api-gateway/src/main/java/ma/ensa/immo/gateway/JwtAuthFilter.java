package ma.ensa.immo.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.*;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/** Point d'entrée unique : valide le JWT, applique les règles d'accès par rôle et propage X-User-Id / X-User-Role. */
@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {
    private final SecretKey key;
    public JwtAuthFilter(@Value("${app.jwt-secret}") String secret) { key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); }

    @Override public int getOrder() { return -1; }

    @Override
    public Mono<Void> filter(ServerWebExchange ex, GatewayFilterChain chain) {
        ServerHttpRequest req = ex.getRequest();
        String path = req.getURI().getPath();
        HttpMethod m = req.getMethod();
        String auth = req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        String uid = null, role = null;
        if (auth != null && auth.startsWith("Bearer ")) {
            try {
                Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(auth.substring(7)).getPayload();
                uid = c.getSubject(); role = c.get("role", String.class);
            } catch (Exception ignored) { /* token invalide => traité comme anonyme */ }
        }
        boolean staff = "ADMIN".equals(role) || "AGENT".equals(role);
        if (!isPublic(path, m) && uid == null) return deny(ex, HttpStatus.UNAUTHORIZED, "Connexion requise ou session expirée");
        if (path.startsWith("/api/auth/users") && !"ADMIN".equals(role)) return deny(ex, HttpStatus.FORBIDDEN, "Réservé à l'administrateur");
        if (needsStaff(path, m) && !staff) return deny(ex, HttpStatus.FORBIDDEN, "Réservé aux agents de l'agence");

        final String fu = uid, fr = role;
        ServerHttpRequest out = req.mutate().headers(h -> { h.remove("X-User-Id"); h.remove("X-User-Role");
            if (fu != null) { h.add("X-User-Id", fu); h.add("X-User-Role", fr); } }).build();
        return chain.filter(ex.mutate().request(out).build());
    }

    private boolean isPublic(String p, HttpMethod m) {
        if (p.equals("/api/auth/login") || p.equals("/api/auth/register")) return true;
        if (HttpMethod.GET.equals(m) && p.startsWith("/api/listings")) return true;
        return HttpMethod.POST.equals(m) && p.equals("/api/requests");
    }

    private boolean needsStaff(String p, HttpMethod m) {
        if (p.startsWith("/api/owners") || p.startsWith("/api/properties")) return true;
        if (p.startsWith("/api/listings")) return !HttpMethod.GET.equals(m);
        if (p.startsWith("/api/requests")) return !(p.equals("/api/requests/mine") || p.startsWith("/api/requests/mine/") || (HttpMethod.POST.equals(m) && p.equals("/api/requests")));
        if (p.startsWith("/api/visits")) return !HttpMethod.GET.equals(m) && p.endsWith("/status");
        return false;
    }

    private Mono<Void> deny(ServerWebExchange ex, HttpStatus st, String msg) {
        ex.getResponse().setStatusCode(st);
        ex.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] b = ("{\"status\":" + st.value() + ",\"message\":\"" + msg + "\"}").getBytes(StandardCharsets.UTF_8);
        return ex.getResponse().writeWith(Mono.just(ex.getResponse().bufferFactory().wrap(b)));
    }
}
