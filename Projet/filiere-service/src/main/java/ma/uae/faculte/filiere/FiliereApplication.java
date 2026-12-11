package ma.uae.faculte.filiere;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée du microservice Filière (CRUD sécurisé OAuth2/JWT + producteur Kafka).
 */
@SpringBootApplication
public class FiliereApplication {

    public static void main(String[] args) {
        SpringApplication.run(FiliereApplication.class, args);
    }
}
