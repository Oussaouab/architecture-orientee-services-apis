package ma.uae.faculte.etudiant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée du microservice Étudiant (CRUD sécurisé OAuth2/JWT, consommateur Kafka et projection locale).
 */
@SpringBootApplication
public class EtudiantApplication {

    public static void main(String[] args) {
        SpringApplication.run(EtudiantApplication.class, args);
    }
}
