package ma.ensa.immo.listing;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
@SpringBootApplication @EnableFeignClients
public class ListingServiceApplication { public static void main(String[] a){ SpringApplication.run(ListingServiceApplication.class,a); } }
