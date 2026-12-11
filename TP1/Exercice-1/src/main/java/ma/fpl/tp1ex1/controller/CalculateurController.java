package ma.fpl.tp1ex1.controller;

import ma.fpl.tp1ex1.entities.Nombres;
import ma.fpl.tp1ex1.service.CalculService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Contrôleur REST v1 exposant le calcul de somme.
 */
@RestController
@RequestMapping("/api/calcul")
public class CalculateurController {

    private final CalculService calculService;

    public CalculateurController(CalculService calculService) {
        this.calculService = calculService;
    }

    /**
     * Calcule la somme de deux nombres obligatoires passés en paramètres de requête.
     *
     * @param n1 premier nombre fini
     * @param n2 second nombre fini
     * @return somme de {@code n1} et {@code n2}
     */
    @GetMapping
    public double calculerSomme(@RequestParam("n1") double n1, @RequestParam("n2") double n2) {
        return calculService.calculerSomme(new Nombres(n1, n2));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleInvalidNumber(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }
}
