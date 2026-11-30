import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * JALON 1 (Fin de l'heure 1) :
 * - Ecrire un validateur qui dit si un sac respecte la capacite et atteint la valeur cible.
 * - Construire des sacs par tirage uniforme (chaque objet admissible a la meme chance).
 * - Verifier que sur le cas test du cours, le taux de succes est proche de 2/3 (~66.67%).
 */
public class Jalon1Uniforme {

    // Represente un objet du probleme du sac a dos (nom, poids, valeur).
    static class Objet {
        final String nom;
        final int poids;
        final int valeur;

        Objet(String nom, int poids, int valeur) {
            this.nom = nom;
            this.poids = poids;
            this.valeur = valeur;
        }
    }

    /**
     * VALIDATEUR (Slide 2) :
     * Verifie deux regles obligatoires pour accepter un sac :
     * 1) poidsTotal <= capacite (le sac ne depasse pas sa limite de poids)
     * 2) valeurTotal >= cible (la valeur visee est atteinte ou depassee)
     */
    static boolean validateur(List<Objet> sac, int capacite, int cible) {
        int poidsTotal = 0;
        int valeurTotal = 0;

        // On additionne le poids et la valeur de chaque objet present dans le sac.
        for (Objet o : sac) {
            poidsTotal += o.poids;
            valeurTotal += o.valeur;
        }

        // Retourne true uniquement si les deux conditions sont vraies en meme temps.
        return poidsTotal <= capacite && valeurTotal >= cible;
    }

    /**
     * UNE TENTATIVE DE CONSTRUCTION UNIFORME (Slides 3 et 4) :
     * On part d'un sac vide et on repete la boucle jusqu'a reussir ou echouer.
     */
    static boolean tentativeUniforme(List<Objet> objets, int capacite, int cible, Random rng) {
        List<Objet> sac = new ArrayList<>();               // Objets actuellement mis dans le sac
        boolean[] utilises = new boolean[objets.size()];   // Evite de prendre deux fois le meme objet
        int poidsActuel = 0;                               // Somme des poids deja dans le sac

        while (true) {
            // Etape 1 : Valider le sac. Si c'est bon, la tentative est un succes !
            if (validateur(sac, capacite, cible)) {
                return true;
            }

            // Etape 2 : Lister les candidats.
            // Un objet est candidat s'il n'a pas encore ete utilise
            // ET si son poids + poidsActuel ne depasse pas la capacite.
            List<Integer> indicesCandidats = new ArrayList<>();
            for (int i = 0; i < objets.size(); i++) {
                if (!utilises[i] && poidsActuel + objets.get(i).poids <= capacite) {
                    indicesCandidats.add(i);
                }
            }

            // Etape 3 : Tirer un objet.
            // S'il n'y a plus aucun objet qui rentre dans le sac, on est bloque -> echec.
            if (indicesCandidats.isEmpty()) {
                return false;
            }

            // Tirage uniforme : chaque candidat a exactement la meme probabilite (1 / taille).
            int positionAleatoire = rng.nextInt(indicesCandidats.size());
            int idxChoisi = indicesCandidats.get(positionAleatoire);

            // Etape 4 : Ajouter l'objet au sac et mettre a jour l'etat, puis recommencer a l'etape 1.
            utilises[idxChoisi] = true;
            Objet o = objets.get(idxChoisi);
            sac.add(o);
            poidsActuel += o.poids;
        }
    }

    public static void main(String[] args) {
        // Force le point decimal '.' dans l'affichage des nombres (ex: 66.67%).
        Locale.setDefault(Locale.US);

        // Cas test du cours (Slides 2 a 7) :
        // A = poids 4, valeur 7
        // B = poids 3, valeur 5
        // C = poids 3, valeur 5
        List<Objet> objets = Arrays.asList(
                new Objet("A", 4, 7),
                new Objet("B", 3, 5),
                new Objet("C", 3, 5)
        );
        int capacite = 6;       // Poids maximal autorise : 6
        int cible = 10;         // Valeur minimale visee : 10
        int nbTentatives = 100_000; // Nombre de simulations pour estimer le taux de succes
        long seed = 42L;        // Graine fixe : permet de rejouer exactement le meme tirage

        // Initialisation du generateur pseudo-aleatoire avec la graine.
        Random rng = new Random(seed);
        int succes = 0;

        // On lance nbTentatives constructions independantes.
        for (int t = 0; t < nbTentatives; t++) {
            if (tentativeUniforme(objets, capacite, cible, rng)) {
                succes++;
            }
        }

        // Calcul du taux de succes et de la reponse decisionnelle (OUI ou INCONNU).
        double taux = (double) succes / nbTentatives;
        String decision = (succes > 0) ? "OUI" : "INCONNU";

        System.out.printf("Decision : %s | Succes : %d/%d | Taux = %.2f%% (attendu ~66.67%%)%n",
                decision, succes, nbTentatives, taux * 100.0);
    }
}
