import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * JALON 2 (Fin de l'heure 2) :
 * - Calculer des probabilites ponderees avec Softmax et une temperature T > 0.
 * - Verifier empiriquement que les frequences de tirage correspondent aux probabilites theoriques.
 * - Integrer ce tirage pondere dans la construction du sac.
 */
public class Jalon2Softmax {

    static class Objet {
        final String nom;
        final int poids;
        final int valeur;

        Objet(String nom, int poids, int valeur) {
            this.nom = nom;
            this.poids = poids;
            this.valeur = valeur;
        }

        // Score de qualite : ici le ratio valeur / poids (Slide 5).
        // Plus ce ratio est eleve, plus l'objet est "rentable" par unite de poids.
        double ratio() {
            return (double) valeur / poids;
        }
    }

    // Meme validateur qu'au Jalon 1.
    static boolean validateur(List<Objet> sac, int capacite, int cible) {
        int p = 0;
        int v = 0;
        for (Objet o : sac) {
            p += o.poids;
            v += o.valeur;
        }
        return p <= capacite && v >= cible;
    }

    /**
     * CALCUL DES PROBABILITES SOFTMAX (Slide 5) :
     * Pour chaque candidat i de score q_i, avec m = max(q_j) et temperature T > 0 :
     *   a_i = exp((q_i - m) / T)
     *   P(i) = a_i / somme(a_j)
     * Soustraire m evite que (q_i - m) / T devienne trop grand et fasse planter Math.exp().
     */
    static double[] probabilitesSoftmax(List<Objet> candidats, double temperature) {
        int n = candidats.size();
        double[] scores = new double[n];

        // 1) Trouver le score maximum m parmi les candidats.
        double m = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            scores[i] = candidats.get(i).ratio();
            if (scores[i] > m) {
                m = scores[i];
            }
        }

        // 2) Calculer a_i = exp((q_i - m) / T) et la somme totale.
        double[] a = new double[n];
        double somme = 0.0;
        for (int i = 0; i < n; i++) {
            a[i] = Math.exp((scores[i] - m) / temperature);
            somme += a[i];
        }

        // 3) Normaliser pour obtenir des probabilites qui somment a 1.0.
        double[] probas = new double[n];
        for (int i = 0; i < n; i++) {
            probas[i] = a[i] / somme;
        }
        return probas;
    }

    /**
     * TIRAGE PAR CUMUL SUR u DANS [0, 1[ (Slide 7) :
     * 1) On tire u uniformement dans [0, 1[ via rng.nextDouble().
     * 2) On additionne les probabilites une par une (cumul).
     * 3) On s'arrete au premier indice ou cumul > u.
     */
    static int tirerIndiceSoftmax(List<Objet> candidats, double temperature, Random rng) {
        double[] probas = probabilitesSoftmax(candidats, temperature);
        double u = rng.nextDouble(); // Nombre aleatoire dans [0.0, 1.0[
        double cumul = 0.0;

        for (int i = 0; i < probas.length; i++) {
            cumul += probas[i];
            if (cumul > u) {
                return i;
            }
        }

        // Securite d'arrondi flottant : retourne le dernier element si u est tres proche de 1.
        return probas.length - 1;
    }

    /**
     * ETAPE 2A : VERIFICATION DES FREQUENCES :
     * On tire nbTirages fois sur la meme liste d'objets et on compare
     * la frequence observee (comptes[i] / nbTirages) a la probabilite theorique.
     */
    static void verifierFrequences(List<Objet> objets, double temperature, int nbTirages, long seed) {
        Random rng = new Random(seed);
        double[] probasTheo = probabilitesSoftmax(objets, temperature);
        int[] comptes = new int[objets.size()];

        for (int t = 0; t < nbTirages; t++) {
            int idx = tirerIndiceSoftmax(objets, temperature, rng);
            comptes[idx]++;
        }

        System.out.printf("=== Verification des frequences (T = %.2f, N = %d) ===%n", temperature, nbTirages);
        for (int i = 0; i < objets.size(); i++) {
            double freqEmp = (double) comptes[i] / nbTirages;
            System.out.printf("Objet %s : Theorique = %.4f | Empirique = %.4f%n",
                    objets.get(i).nom, probasTheo[i], freqEmp);
        }
        System.out.println();
    }

    /**
     * ETAPE 2B : INTEGRATION A LA CONSTRUCTION :
     * Meme boucle qu'au Jalon 1, mais l'etape 3 utilise tirerIndiceSoftmax()
     * au lieu d'un tirage uniforme.
     */
    static boolean tentativeSoftmax(List<Objet> objets, int capacite, int cible, double temperature, Random rng) {
        List<Objet> sac = new ArrayList<>();
        boolean[] utilises = new boolean[objets.size()];
        int poidsActuel = 0;

        while (true) {
            // 1. Valider le sac
            if (validateur(sac, capacite, cible)) {
                return true;
            }

            // 2. Lister les candidats non utilises qui tiennent encore
            List<Objet> candidats = new ArrayList<>();
            List<Integer> indicesOriginaux = new ArrayList<>();
            for (int i = 0; i < objets.size(); i++) {
                if (!utilises[i] && poidsActuel + objets.get(i).poids <= capacite) {
                    candidats.add(objets.get(i));
                    indicesOriginaux.add(i);
                }
            }

            // 3. Tirer un candidat selon Softmax (ou echouer si aucun candidat)
            if (candidats.isEmpty()) {
                return false;
            }
            int idxDansCandidats = tirerIndiceSoftmax(candidats, temperature, rng);
            int idxOriginal = indicesOriginaux.get(idxDansCandidats);

            // 4. Ajouter l'objet et mettre a jour le sac
            utilises[idxOriginal] = true;
            Objet choisi = objets.get(idxOriginal);
            sac.add(choisi);
            poidsActuel += choisi.poids;
        }
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.US);

        List<Objet> objets = Arrays.asList(
                new Objet("A", 4, 7),
                new Objet("B", 3, 5),
                new Objet("C", 3, 5)
        );
        int capacite = 6;
        int cible = 10;
        int nbTentatives = 100_000;
        long seed = 42L;

        // 1) Verifier les frequences a T = 0.10 (exemple de la Slide 7)
        verifierFrequences(objets, 0.10, nbTentatives, seed);

        // 2) Evaluer la construction ponderee a T = 0.10 sur le cas test
        Random rng = new Random(seed);
        int succes = 0;
        for (int t = 0; t < nbTentatives; t++) {
            if (tentativeSoftmax(objets, capacite, cible, 0.10, rng)) {
                succes++;
            }
        }

        double taux = (double) succes / nbTentatives;
        System.out.printf("Construction Softmax (T=0.10) : Taux de succes = %.2f%% (attendu ~46.50%%)%n",
                taux * 100.0);
    }
}
