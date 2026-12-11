package ma.fpl.banquesecured;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée du microservice bancaire sécurisé (TP2 Exercice 2).
 */
@SpringBootApplication
public class BanqueSecuredApplication {

    public static void main(String[] args) {
        SpringApplication.run(BanqueSecuredApplication.class, args);
    }
}
