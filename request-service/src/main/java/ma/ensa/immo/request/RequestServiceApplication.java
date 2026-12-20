package ma.ensa.immo.request;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
@SpringBootApplication @EnableFeignClients
public class RequestServiceApplication { public static void main(String[] a){ SpringApplication.run(RequestServiceApplication.class,a); } }
