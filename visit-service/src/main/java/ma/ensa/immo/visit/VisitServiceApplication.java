package ma.ensa.immo.visit;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
@SpringBootApplication @EnableFeignClients
public class VisitServiceApplication { public static void main(String[] a){ SpringApplication.run(VisitServiceApplication.class,a); } }
