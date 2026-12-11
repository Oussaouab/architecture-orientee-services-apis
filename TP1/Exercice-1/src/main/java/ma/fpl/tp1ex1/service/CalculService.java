package ma.fpl.tp1ex1.service;

import ma.fpl.tp1ex1.entities.Nombres;
import org.springframework.stereotype.Service;

/**
 * Service métier chargé du calcul de la somme de deux nombres.
 */
@Service
public class CalculService {

    /**
     * Calcule la somme des deux valeurs portées par {@link Nombres}.
     *
     * @param nbrs objet contenant les deux opérandes finis
     * @return somme finie de {@code n1} et {@code n2}
     * @throws IllegalArgumentException si l'objet est nul ou si une valeur/somme n'est pas finie
     */
    public double calculerSomme(Nombres nbrs) {
        if (nbrs == null) {
            throw new IllegalArgumentException("L'objet Nombres ne doit pas être nul.");
        }
        double n1 = nbrs.getN1();
        double n2 = nbrs.getN2();
        if (!Double.isFinite(n1) || !Double.isFinite(n2)) {
            throw new IllegalArgumentException("Les paramètres n1 et n2 doivent être des nombres finis.");
        }
        double somme = n1 + n2;
        if (!Double.isFinite(somme)) {
            throw new IllegalArgumentException("Le résultat du calcul dépasse la plage des nombres finis.");
        }
        return somme;
    }
}
