import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * JALON 3 (Fin de l'heure 3) :
 * - Comparer plusieurs strategies (uniforme, glouton T=0, softmax a differentes temperatures)
 *   et deux fonctions de qualite (VALEUR ou RATIO valeur/poids) sur les memes instances.
 * - Consigner la graine (seed) et le nombre de tentatives pour garantir la reproductibilite.
 * - Produire un tableau de resultats pret pour l'interpretation.
 */
public class Jalon3Comparaison {

    // Deux fonctions de qualite possibles pour le score q_i (Slide 8)
    enum ModeScore {
        VALEUR, // q_i = valeur de l'objet
        RATIO   // q_i = valeur / poids de l'objet
    }

    static class Objet {
        final String nom;
        final int poids;
        final int valeur;

        Objet(String nom, int poids, int valeur) {
            this.nom = nom;
            this.poids = poids;
            this.valeur = valeur;
        }

        // Calcule le score q_i selon le mode choisi.
        double score(ModeScore mode) {
            if (mode == ModeScore.VALEUR) {
                return (double) valeur;
            }
            return (double) valeur / poids;
        }
    }

    // Regroupe les donnees d'un probleme de sac a dos (objets, capacite, cible).
    static class Instance {
        final String nom;
        final List<Objet> objets;
        final int capacite;
        final int cible;

        Instance(String nom, List<Objet> objets, int capacite, int cible) {
            this.nom = nom;
            this.objets = objets;
            this.capacite = capacite;
            this.cible = cible;
        }
    }

    // Verifie que poidsTotal <= capacite et valeurTotal >= cible.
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
     * SELECTION UNIFIEE :
     * - temperature < 0  : tirage uniforme (chaque candidat a 1 / n de chance)
     * - temperature == 0 : choix glouton (prend toujours le candidat au score maximal)
     * - temperature > 0  : tirage Softmax pondere par exp((q_i - m) / T)
     */
    static int choisirIndice(List<Objet> candidats, ModeScore mode, double temperature, Random rng) {
        int n = candidats.size();

        // Cas 1 : Tirage uniforme
        if (temperature < 0) {
            return rng.nextInt(n);
        }

        // Calcul des scores et du score maximal m
        double[] scores = new double[n];
        double m = Double.NEGATIVE_INFINITY;
        int idxMax = 0;
        for (int i = 0; i < n; i++) {
            scores[i] = candidats.get(i).score(mode);
            if (scores[i] > m) {
                m = scores[i];
                idxMax = i;
            }
        }

        // Cas 2 : Choix glouton deterministe (limite T -> 0)
        if (temperature == 0.0) {
            return idxMax;
        }

        // Cas 3 : Tirage Softmax avec temperature T > 0
        double[] a = new double[n];
        double somme = 0.0;
        for (int i = 0; i < n; i++) {
            a[i] = Math.exp((scores[i] - m) / temperature);
            somme += a[i];
        }

        // Tirage par cumul avec u dans [0, 1[ (Slide 7)
        double u = rng.nextDouble();
        double cumul = 0.0;
        for (int i = 0; i < n; i++) {
            cumul += a[i] / somme;
            if (cumul > u) {
                return i;
            }
        }
        return n - 1;
    }

    // Execute une tentative complete de construction du sac.
    static boolean tentative(Instance inst, ModeScore mode, double temperature, Random rng) {
        List<Objet> sac = new ArrayList<>();
        boolean[] utilises = new boolean[inst.objets.size()];
        int poidsActuel = 0;

        while (true) {
            // 1. Valider le sac
            if (validateur(sac, inst.capacite, inst.cible)) {
                return true;
            }

            // 2. Lister les candidats admissibles
            List<Objet> candidats = new ArrayList<>();
            List<Integer> orig = new ArrayList<>();
            for (int i = 0; i < inst.objets.size(); i++) {
                Objet o = inst.objets.get(i);
                if (!utilises[i] && poidsActuel + o.poids <= inst.capacite) {
                    candidats.add(o);
                    orig.add(i);
                }
            }

            // 3. Si aucun candidat ne rentre, echec de la tentative
            if (candidats.isEmpty()) {
                return false;
            }

            // Sinon, tirer un candidat et l'ajouter au sac (etape 4)
            int idxDansCandidats = choisirIndice(candidats, mode, temperature, rng);
            int idxOriginal = orig.get(idxDansCandidats);

            utilises[idxOriginal] = true;
            Objet choisi = inst.objets.get(idxOriginal);
            sac.add(choisi);
            poidsActuel += choisi.poids;
        }
    }

    // Lance 'budget' tentatives avec la meme graine 'seed' et affiche une ligne du tableau.
    static void evaluerConfig(Instance inst, String label, ModeScore mode, double temp, int budget, long seed) {
        Random rng = new Random(seed);
        int succes = 0;

        for (int t = 0; t < budget; t++) {
            if (tentative(inst, mode, temp, rng)) {
                succes++;
            }
        }

        // OUI : au moins une solution valide trouvee ; INCONNU : aucune trouvee dans le budget imparti.
        String decision = (succes > 0) ? "OUI" : "INCONNU";
        double taux = (double) succes / budget * 100.0;
        System.out.printf("%-26s | %-8s | %13.2f%%%n", label, decision, taux);
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.US);

        long seed = 42L;      // Graine consignee pour la reproductibilite
        int budget = 100_000; // Meme nombre de tentatives par configuration

        // Plusieurs instances de taille et de structure differentes (Slide 8)
        List<Instance> instances = Arrays.asList(
                new Instance(
                        "Cas test cours (3 obj, W=6, cible=10)",
                        Arrays.asList(
                                new Objet("A", 4, 7),
                                new Objet("B", 3, 5),
                                new Objet("C", 3, 5)
                        ),
                        6, 10
                ),
                new Instance(
                        "Instance moyenne (6 obj, W=12, cible=22)",
                        Arrays.asList(
                                new Objet("O1", 2, 5), new Objet("O2", 3, 7),
                                new Objet("O3", 4, 8), new Objet("O4", 5, 9),
                                new Objet("O5", 2, 4), new Objet("O6", 6, 11)
                        ),
                        12, 22
                )
        );

        System.out.printf("Comparaison reproductible (Graine = %d, Budget = %d tentatives)%n", seed, budget);

        for (Instance inst : instances) {
            System.out.println("\n=== " + inst.nom + " ===");
            System.out.printf("%-26s | %-8s | %-15s%n", "Strategie", "Decision", "Taux de succes");
            System.out.println("--------------------------------------------------------");

            // Reference : tirage uniforme (temp = -1.0)
            evaluerConfig(inst, "Uniforme (reference)", ModeScore.RATIO, -1.0, budget, seed);

            // Choix glouton : temperature = 0.0
            evaluerConfig(inst, "Glouton (ratio, T=0)", ModeScore.RATIO, 0.0, budget, seed);

            // Softmax avec ratio (valeur/poids) et differentes temperatures positives
            evaluerConfig(inst, "Softmax (ratio, T=0.02)", ModeScore.RATIO, 0.02, budget, seed);
            evaluerConfig(inst, "Softmax (ratio, T=0.10)", ModeScore.RATIO, 0.10, budget, seed);
            evaluerConfig(inst, "Softmax (ratio, T=0.40)", ModeScore.RATIO, 0.40, budget, seed);

            // Softmax avec score = valeur brute
            evaluerConfig(inst, "Softmax (valeur, T=1.00)", ModeScore.VALEUR, 1.00, budget, seed);
        }
    }
}
