import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class ExerciceSacADos {

    static final long SEED = 20261130L;
    static final int NB_TENTATIVES = 100_000;

    enum ModeTirage {
        UNIFORME,
        GLOUTON,
        SOFTMAX
    }

    enum TypeScore {
        VALEUR,
        RATIO
    }

    record Objet(String nom, int poids, int valeur) {
        double score(TypeScore type) {
            return type == TypeScore.VALEUR ? valeur : (double) valeur / poids;
        }
    }

    record Instance(String nom, List<Objet> objets, int capacite, int cible) {}

    // --- JALON 1 : Validateur ---
    static boolean estValide(List<Objet> sac, int capacite, int cible) {
        int poids = 0;
        int valeur = 0;
        for (Objet o : sac) {
            poids += o.poids();
            valeur += o.valeur();
        }
        return poids <= capacite && valeur >= cible;
    }

    // --- JALON 2 : Probabilités Softmax & tirage par cumul ---
    static double[] probasSoftmax(List<Objet> candidats, TypeScore typeScore, double temperature) {
        int n = candidats.size();
        double[] scores = new double[n];
        double maxScore = Double.NEGATIVE_INFINITY;

        for (int i = 0; i < n; i++) {
            scores[i] = candidats.get(i).score(typeScore);
            if (scores[i] > maxScore) {
                maxScore = scores[i];
            }
        }

        double[] expScores = new double[n];
        double somme = 0.0;
        for (int i = 0; i < n; i++) {
            expScores[i] = Math.exp((scores[i] - maxScore) / temperature);
            somme += expScores[i];
        }

        double[] probas = new double[n];
        for (int i = 0; i < n; i++) {
            probas[i] = expScores[i] / somme;
        }
        return probas;
    }

    static Objet tirerObjet(List<Objet> candidats, Random rng, ModeTirage mode, TypeScore typeScore, double temperature) {
        if (candidats.isEmpty()) {
            return null;
        }
        if (mode == ModeTirage.UNIFORME) {
            return candidats.get(rng.nextInt(candidats.size()));
        }
        if (mode == ModeTirage.GLOUTON || temperature == 0.0) {
            Objet meilleur = candidats.get(0);
            for (Objet o : candidats) {
                if (o.score(typeScore) > meilleur.score(typeScore)) {
                    meilleur = o;
                }
            }
            return meilleur;
        }

        double[] probas = probasSoftmax(candidats, typeScore, temperature);
        double u = rng.nextDouble(); // u dans [0, 1[
        double cumul = 0.0;
        for (int i = 0; i < candidats.size(); i++) {
            cumul += probas[i];
            if (cumul > u) {
                return candidats.get(i);
            }
        }
        return candidats.get(candidats.size() - 1);
    }

    static void verifierFrequences(List<Objet> objets, TypeScore typeScore, double temperature, int nbTirages, long seed) {
        Random rng = new Random(seed);
        double[] theo = probasSoftmax(objets, typeScore, temperature);
        int[] counts = new int[objets.size()];

        for (int i = 0; i < nbTirages; i++) {
            Objet choisi = tirerObjet(objets, rng, ModeTirage.SOFTMAX, typeScore, temperature);
            counts[objets.indexOf(choisi)]++;
        }

        System.out.printf("Vérification fréquences (%s, T=%.2f, N=%d) :%n", typeScore, temperature, nbTirages);
        for (int i = 0; i < objets.size(); i++) {
            System.out.printf("  %s -> théorique: %.4f | empirique: %.4f%n",
                    objets.get(i).nom(), theo[i], (double) counts[i] / nbTirages);
        }
        System.out.println();
    }

    // --- Construction d'une tentative (Jalon 1 & Jalon 2) ---
    static boolean tenterConstruction(Instance inst, Random rng, ModeTirage mode, TypeScore typeScore, double temperature) {
        List<Objet> sac = new ArrayList<>();
        boolean[] pris = new boolean[inst.objets().size()];
        int poidsCourant = 0;

        while (true) {
            if (estValide(sac, inst.capacite(), inst.cible())) {
                return true;
            }

            List<Objet> candidats = new ArrayList<>();
            List<Integer> indexOriginaux = new ArrayList<>();
            for (int i = 0; i < inst.objets().size(); i++) {
                Objet o = inst.objets().get(i);
                if (!pris[i] && poidsCourant + o.poids() <= inst.capacite()) {
                    candidats.add(o);
                    indexOriginaux.add(i);
                }
            }

            if (candidats.isEmpty()) {
                return false;
            }

            Objet choisi = tirerObjet(candidats, rng, mode, typeScore, temperature);
            int pos = candidats.indexOf(choisi);
            pris[indexOriginaux.get(pos)] = true;
            sac.add(choisi);
            poidsCourant += choisi.poids();
        }
    }

    static double evaluerTauxSucces(Instance inst, int budget, long seed, ModeTirage mode, TypeScore typeScore, double temperature) {
        Random rng = new Random(seed);
        int succes = 0;
        for (int i = 0; i < budget; i++) {
            if (tenterConstruction(inst, rng, mode, typeScore, temperature)) {
                succes++;
            }
        }
        return (double) succes / budget;
    }

    // --- Jalon 3 : Comparaison ---
    public static void main(String[] args) {
        Locale.setDefault(Locale.US);

        Instance casTest = new Instance(
                "Cas test (W=6, cible=10)",
                List.of(new Objet("A", 4, 7), new Objet("B", 3, 5), new Objet("C", 3, 5)),
                6,
                10
        );

        Instance instance2 = new Instance(
                "Instance 2 (W=10, cible=17)",
                List.of(
                        new Objet("X1", 2, 4),
                        new Objet("X2", 3, 6),
                        new Objet("X3", 4, 7),
                        new Objet("X4", 5, 8),
                        new Objet("X5", 2, 3)
                ),
                10,
                17
        );

        // Jalon 1
        double tauxUnif = evaluerTauxSucces(casTest, NB_TENTATIVES, SEED, ModeTirage.UNIFORME, TypeScore.RATIO, 0.0);
        System.out.printf("Jalon 1 - Tirage uniforme sur cas test : %.2f%% (cible ~66.67%%)%n%n", tauxUnif * 100.0);

        // Jalon 2
        verifierFrequences(casTest.objets(), TypeScore.RATIO, 0.10, NB_TENTATIVES, SEED);

        // Jalon 3
        for (Instance inst : Arrays.asList(casTest, instance2)) {
            System.out.println("=== " + inst.nom() + " ===");
            afficher("Uniforme", inst, ModeTirage.UNIFORME, TypeScore.RATIO, 0.0);
            afficher("Glouton (T=0, ratio)", inst, ModeTirage.GLOUTON, TypeScore.RATIO, 0.0);
            afficher("Softmax (T=0.10, ratio)", inst, ModeTirage.SOFTMAX, TypeScore.RATIO, 0.10);
            afficher("Softmax (T=0.40, ratio)", inst, ModeTirage.SOFTMAX, TypeScore.RATIO, 0.40);
            afficher("Softmax (T=1.00, valeur)", inst, ModeTirage.SOFTMAX, TypeScore.VALEUR, 1.00);
            System.out.println();
        }
    }

    static void afficher(String label, Instance inst, ModeTirage mode, TypeScore type, double temp) {
        double taux = evaluerTauxSucces(inst, NB_TENTATIVES, SEED, mode, type, temp);
        String decision = taux > 0.0 ? "OUI" : "INCONNU";
        System.out.printf("%-26s | %-7s | %6.2f%%%n", label, decision, taux * 100.0);
    }
}
