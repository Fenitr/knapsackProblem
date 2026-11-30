import java.util.ArrayList; // Pour créer des listes dynamiques (dont la taille peut changer)
import java.util.Arrays;    // Pour créer rapidement une liste à partir d'éléments fixes
import java.util.List;      // Interface générale pour manipuler des listes
import java.util.Locale;    // Pour formater les nombres avec un point (ex: 66.67) de manière uniforme
import java.util.Random;    // Pour générer des nombres aléatoires de façon reproductible

public class Jalon1 {

    // Classe "Objet" : représente un objet du sac à dos avec son nom, son poids et sa valeur.
    // On met "static" car cette classe est imbriquée dans Jalon1Uniforme et utilisée par main().
    static class Objet {
        final String nom; // "final" signifie que la valeur ne changera plus après création
        final int poids;  // Poids de l'objet (noté w_i dans le cours)
        final int valeur; // Valeur de l'objet (notée v_i dans le cours)

        // Constructeur : permet de créer un Objet avec new Objet("A", 4, 7)
        Objet(String nom, int poids, int valeur) {
            this.nom = nom;
            this.poids = poids;
            this.valeur = valeur;
        }
    }

    // =========================================================================
    // ÉTAPE CLÉ DU JALON 1 : LE VALIDATEUR (Diapositive 2 du cours)
    // =========================================================================
    // Vérifie si le contenu actuel du "sac" respecte deux règles :
    //   1) Le poids total ne dépasse pas la capacité maximale du sac (poidsTotal <= capacite)
    //   2) La valeur totale atteint ou dépasse la cible demandée (valeurTotal >= cible)
    // Retourne "true" si les deux règles sont vraies, "false" sinon.
    static boolean validateur(List<Objet> sac, int capacite, int cible) {
        int poidsTotal = 0;  // Accumulateur pour additionner les poids des objets dans le sac
        int valeurTotal = 0; // Accumulateur pour additionner les valeurs des objets dans le sac

        // Boucle "pour chaque objet o dans la liste sac"
        for (Objet o : sac) {
            poidsTotal += o.poids;   // Équivalent à : poidsTotal = poidsTotal + o.poids
            valeurTotal += o.valeur; // Équivalent à : valeurTotal = valeurTotal + o.valeur
        }

        // L'opérateur "&&" signifie "ET" : il faut que les deux conditions soient vraies
        return poidsTotal <= capacite && valeurTotal >= cible;
    }

    // =========================================================================
    // UNE TENTATIVE DE CONSTRUCTION PAR TIRAGE UNIFORME (Diapositives 3 & 4)
    // =========================================================================
    // On part d'un sac vide et on ajoute des objets un par un au hasard (tous ont la
    // même chance d'être choisis parmi ceux qui tiennent encore).
    // Retourne "true" si on réussit à valider le sac, "false" si on est bloqué (échec).
    static boolean tentativeUniforme(List<Objet> objets, int capacite, int cible, Random rng) {
        List<Objet> sac = new ArrayList<>(); // Au début, le sac est vide
        boolean[] utilises = new boolean[objets.size()]; // Tableau de booléens (tous à "false" au départ)
                                                         // Sert à savoir si l'objet à l'indice i est déjà pris
        int poidsActuel = 0; // Poids cumulé des objets actuellement mis dans le sac

        // Boucle infinie contrôlée : on en sortira par "return true" (succès) ou "return false" (échec)
        while (true) {

            // 1. VALIDER LE SAC :
            // On teste dès le début de chaque tour (utile par exemple si la cible vaut 0)
            if (validateur(sac, capacite, cible)) {
                return true; // Tentative réussie !
            }

            // 2. LISTER LES CANDIDATS :
            // Un objet est candidat s'il n'a pas encore été utilisé (!utilises[i])
            // ET si son poids ajouté au poidsActuel ne dépasse pas la capacité du sac.
            List<Integer> indicesCandidats = new ArrayList<>();
            for (int i = 0; i < objets.size(); i++) {
                Objet o = objets.get(i);
                if (!utilises[i] && poidsActuel + o.poids <= capacite) {
                    indicesCandidats.add(i); // On garde l'indice i de l'objet dans la liste "objets"
                }
            }

            // 3. TIRER UN OBJET :
            // Si aucun objet ne rentre plus, on ne peut plus progresser -> la tentative échoue.
            if (indicesCandidats.isEmpty()) {
                return false;
            }

            // rng.nextInt(k) tire un entier au hasard entre 0 (inclus) et k (exclus),
            // avec une probabilité uniforme (1/k pour chaque choix).
            int positionAleatoire = rng.nextInt(indicesCandidats.size());
            int idxChoisi = indicesCandidats.get(positionAleatoire);

            // 4. AJOUTER L'OBJET ET METTRE À JOUR :
            utilises[idxChoisi] = true;      // On marque cet objet comme déjà pris
            Objet choisi = objets.get(idxChoisi);
            sac.add(choisi);                 // On le place dans le sac
            poidsActuel += choisi.poids;     // On met à jour le poids total du sac
            // Puis la boucle "while (true)" revient automatiquement à l'étape 1 (valider le sac)
        }
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.US); // Garantit l'affichage avec un point décimal (ex: 66.67%)

        // Cas test du cours (diapositive 2) : objets A, B, C
        List<Objet> objets = Arrays.asList(
                new Objet("A", 4, 7), // Poids = 4, Valeur = 7
                new Objet("B", 3, 5), // Poids = 3, Valeur = 5
                new Objet("C", 3, 5)  // Poids = 3, Valeur = 5
        );
        int capacite = 6;       // Capacité maximale du sac : 6
        int cible = 10;         // Valeur minimale à atteindre : 10
        int nbTentatives = 100_000; // Nombre de simulations (plus c'est grand, plus on est proche de 2/3)
        long seed = 42L;        // "Graine" aléatoire : fixer seed rend l'expérience reproductible à l'identique

        Random rng = new Random(seed); // Générateur aléatoire initialisé avec la graine
        int succes = 0;                // Compteur du nombre de tentatives réussies

        // On répète nbTentatives fois une construction complète depuis un sac vide
        for (int t = 0; t < nbTentatives; t++) {
            if (tentativeUniforme(objets, capacite, cible, rng)) {
                succes++;
            }
        }

        // Attention : en Java, diviser deux "int" ferait une division entière (ex: 66667 / 100000 = 0).
        // On convertit "succes" en "double" pour obtenir un nombre décimal (ex: 0.66667).
        double taux = (double) succes / nbTentatives;

        // Selon la diapositive 2 : "OUI" si au moins une solution est validée, sinon "INCONNU"
        String decision = (succes > 0) ? "OUI" : "INCONNU";

        System.out.printf("Décision : %s | Succès : %d/%d | Taux = %.2f%% (attendu ~66.67%%)%n",
                decision, succes, nbTentatives, taux * 100.0);
    }
}
```[cite: 4]

---

## Jalon 2 : Tirage pondéré (Softmax) et intégration à la construction (`Jalon2Softmax.java`)

```java
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class Jalon2Softmax {

    // Représente un objet avec son nom, son poids et sa valeur
    static class Objet {
        final String nom;
        final int poids;
        final int valeur;

        Objet(String nom, int poids, int valeur) {
            this.nom = nom;
            this.poids = poids;
            this.valeur = valeur;
        }

        // Score de qualité "valeur / poids" (diapositive 5).
        // On convertit en "double" pour éviter la division entière en Java.
        double ratio() {
            return (double) valeur / poids;
        }
    }

    // Validateur identique au Jalon 1 : vérifie poids <= capacité ET valeur >= cible
    static boolean validateur(List<Objet> sac, int capacite, int cible) {
        int p = 0;
        int v = 0;
        for (Objet o : sac) {
            p += o.poids;
            v += o.valeur;
        }
        return p <= capacite && v >= cible;
    }

    // =========================================================================
    // CALCUL DES PROBABILITÉS SOFTMAX (Diapositive 5)
    // Formule : a_i = exp((q_i - m) / T) et P(i) = a_i / somme(a_j)
    // où q_i est le score de qualité de l'objet i, m est le score maximum parmi
    // les candidats, et T > 0 est la température.
    // =========================================================================
    static double[] probabilitesSoftmax(List<Objet> candidats, double temperature) {
        int n = candidats.size();
        double[] scores = new double[n];

        // 1. On calcule le score q_i de chaque candidat et on cherche le maximum m.
        // Soustraire m avant Math.exp(...) évite que l'exponentielle devienne trop grande (overflow).
        double m = Double.NEGATIVE_INFINITY; // Plus petit nombre réel possible au départ
        for (int i = 0; i < n; i++) {
            scores[i] = candidats.get(i).ratio();
            if (scores[i] > m) {
                m = scores[i];
            }
        }

        // 2. On calcule le poids exponentiel a_i pour chaque candidat et leur somme totale
        double[] a = new double[n];
        double somme = 0.0;
        for (int i = 0; i < n; i++) {
            a[i] = Math.exp((scores[i] - m) / temperature);
            somme += a[i];
        }

        // 3. On normalise chaque poids en divisant par "somme" afin que les probabilités totalisent 1.0
        double[] probas = new double[n];
        for (int i = 0; i < n; i++) {
            probas[i] = a[i] / somme;
        }
        return probas;
    }

    // =========================================================================
    // TIRAGE D'UN CANDIDAT PAR CUMUL DE PROBABILITÉS (Diapositive 7)
    // On tire un nombre u au hasard dans [0, 1[.
    // On additionne les probabilités une par une : le premier cumul strictement
    // supérieur à u désigne l'objet choisi.
    // =========================================================================
    static int tirerIndiceSoftmax(List<Objet> candidats, double temperature, Random rng) {
        double[] probas = probabilitesSoftmax(candidats, temperature);
        double u = rng.nextDouble(); // Tire un réel uniforme dans [0.0, 1.0[
        double cumul = 0.0;          // Somme cumulative des probabilités parcourues

        for (int i = 0; i < probas.length; i++) {
            cumul += probas[i];      // Borne supérieure de l'intervalle associé à l'objet i
            if (cumul > u) {         // Condition stricte ">" comme indiqué sur la diapositive 7
                return i;
            }
        }

        // Sécurité d'arrondi flottant (si cumul vaut 0.9999999999999999 et u est très proche de 1)
        return probas.length - 1;
    }

    // =========================================================================
    // JALON 2A : VÉRIFIER LES FRÉQUENCES DU TIRAGE PONDÉRÉ
    // Avant d'intégrer le tirage pondéré dans la construction du sac, on teste
    // qu'il produit bien des fréquences proches des probabilités théoriques.
    // =========================================================================
    static void verifierFrequences(List<Objet> objets, double temperature, int nbTirages, long seed) {
        Random rng = new Random(seed);
        double[] probasTheo = probabilitesSoftmax(objets, temperature);
        int[] comptes = new int[objets.size()]; // Compte combien de fois chaque objet est tiré

        // On effectue nbTirages tirages indépendants
        for (int t = 0; t < nbTirages; t++) {
            int idx = tirerIndiceSoftmax(objets, temperature, rng);
            comptes[idx]++;
        }

        System.out.printf("=== Vérification des fréquences (T = %.2f, N = %d) ===%n", temperature, nbTirages);
        for (int i = 0; i < objets.size(); i++) {
            double freqEmp = (double) comptes[i] / nbTirages; // Fréquence observée dans la simulation
            System.out.printf("Objet %s : Théorique = %.4f | Empirique = %.4f%n",
                    objets.get(i).nom, probasTheo[i], freqEmp);
        }
        System.out.println();
    }

    // =========================================================================
    // JALON 2B : INTÉGRER LE TIRAGE PONDÉRÉ À LA CONSTRUCTION DU SAC
    // La boucle reste la même qu'au Jalon 1 : seul le choix du candidat change.
    // =========================================================================
    static boolean tentativeSoftmax(List<Objet> objets, int capacite, int cible, double temperature, Random rng) {
        List<Objet> sac = new ArrayList<>();
        boolean[] utilises = new boolean[objets.size()];
        int poidsActuel = 0;

        while (true) {
            // 1. Valider le sac
            if (validateur(sac, capacite, cible)) {
                return true;
            }

            // 2. Lister les candidats (objets non utilisés qui tiennent encore dans la capacité restante)
            List<Objet> candidats = new ArrayList<>();
            List<Integer> indicesOriginaux = new ArrayList<>();
            for (int i = 0; i < objets.size(); i++) {
                if (!utilises[i] && poidsActuel + objets.get(i).poids <= capacite) {
                    candidats.add(objets.get(i));
                    indicesOriginaux.add(i); // On garde la trace de l'indice dans "objets"
                }
            }

            // 3. Tirer un objet selon Softmax (si aucun candidat possible -> échec)
            if (candidats.isEmpty()) {
                return false;
            }
            int idxDansCandidats = tirerIndiceSoftmax(candidats, temperature, rng);
            int idxOriginal = indicesOriginaux.get(idxDansCandidats);

            // 4. Ajouter l'objet et mettre à jour le sac et le poids courant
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

        // 1. Vérification des fréquences sur l'exemple de la diapositive 7 (T = 0.10)
        verifierFrequences(objets, 0.10, nbTentatives, seed);

        // 2. Exécution de la construction avec tirage pondéré Softmax à T = 0.10
        Random rng = new Random(seed);
        int succes = 0;
        for (int t = 0; t < nbTentatives; t++) {
            if (tentativeSoftmax(objets, capacite, cible, 0.10, rng)) {
                succes++;
            }
        }

        System.out.printf("Construction Softmax (T=0.10) : Taux de succès = %.2f%% (attendu ~46.50%%)%n",
                (double) succes / nbTentatives * 100.0);
    }
}
```[cite: 4]

---

## Jalon 3 : Comparaison des taux de succès (`Jalon3Comparaison.java`)

```java
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class Jalon3Comparaison {

    // Deux façons d'évaluer la qualité d'un objet (diapositive 8) :
    // - VALEUR : score = valeur de l'objet (v_i)
    // - RATIO  : score = valeur divisée par le poids (v_i / w_i)
    enum ModeScore {
        VALEUR,
        RATIO
    }

    // Représente un objet du problème du sac à dos
    static class Objet {
        final String nom;
        final int poids;
        final int valeur;

        Objet(String nom, int poids, int valeur) {
            this.nom = nom;
            this.poids = poids;
            this.valeur = valeur;
        }

        // Retourne le score de l'objet selon le mode choisi
        double score(ModeScore mode) {
            if (mode == ModeScore.VALEUR) {
                return (double) valeur;
            }
            return (double) valeur / poids;
        }
    }

    // Représente une instance complète : un ensemble d'objets, une capacité et une valeur cible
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

    // Validateur : vérifie que le poids total ne dépasse pas la capacité
    // et que la valeur totale est au moins égale à la cible
    static boolean validateur(List<Objet> sac, int capacite, int cible) {
        int p = 0;
        int v = 0;
        for (Objet o : sac) {
            p += o.poids;
            v += o.valeur;
        }
        return p <= capacite && v >= cible;
    }

    // Fonction unifiée de sélection d'un candidat selon la stratégie :
    // - si temperature < 0 : tirage UNIFORME (chaque candidat a la même probabilité)
    // - si temperature == 0 : choix GLOUTON déterministe (on prend toujours le score maximal)
    // - si temperature > 0 : tirage pondéré SOFTMAX avec température T
    static int choisirIndice(List<Objet> candidats, ModeScore mode, double temperature, Random rng) {
        int n = candidats.size();

        // Cas 1 : Tirage uniforme
        if (temperature < 0) {
            return rng.nextInt(n);
        }

        // Calcul des scores et recherche du maximum m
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

        // Cas 2 : Choix glouton (T = 0)
        if (temperature == 0.0) {
            return idxMax;
        }

        // Cas 3 : Softmax (T > 0)
        double[] a = new double[n];
        double somme = 0.0;
        for (int i = 0; i < n; i++) {
            a[i] = Math.exp((scores[i] - m) / temperature);
            somme += a[i];
        }

        // Tirage par cumul avec u dans [0, 1[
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

    // Exécute une tentative de construction d'un sac valide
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

            // 3. Tirer un objet (si plus aucun candidat, échec de la tentative)
            if (candidats.isEmpty()) {
                return false;
            }
            int idxDansCandidats = choisirIndice(candidats, mode, temperature, rng);
            int idxOriginal = orig.get(idxDansCandidats);

            // 4. Ajouter l'objet et mettre à jour l'état du sac
            utilises[idxOriginal] = true;
            Objet choisi = inst.objets.get(idxOriginal);
            sac.add(choisi);
            poidsActuel += choisi.poids;
        }
    }

    // Lance "budget" tentatives avec la même graine "seed" pour garantir la reproductibilité,
    // puis affiche la décision ("OUI" ou "INCONNU") et le taux de succès en pourcentage.
    static void evaluerConfig(Instance inst, String label, ModeScore mode, double temp, int budget, long seed) {
        Random rng = new Random(seed); // Réinitialise la graine pour chaque configuration
        int succes = 0;

        for (int t = 0; t < budget; t++) {
            if (tentative(inst, mode, temp, rng)) {
                succes++;
            }
        }

        String decision = (succes > 0) ? "OUI" : "INCONNU";
        double taux = (double) succes / budget * 100.0;
        System.out.printf("%-26s | %-8s | %13.2f%%%n", label, decision, taux);
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.US);

        long seed = 42L;     // Graine consignée pour rejouer exactement les mêmes tirages
        int budget = 100_000; // Même nombre de tentatives pour chaque configuration

        // Plusieurs instances de tailles et difficultés variées (diapositive 8)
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
            System.out.printf("%-26s | %-8s | %-15s%n", "Stratégie", "Décision", "Taux de succès");
            System.out.println("--------------------------------------------------------");

            // Référence uniforme (température négative = mode uniforme)
            evaluerConfig(inst, "Uniforme (référence)", ModeScore.RATIO, -1.0, budget, seed);
            // Glouton pur (T = 0) avec le ratio valeur/poids
            evaluerConfig(inst, "Glouton (ratio, T=0)", ModeScore.RATIO, 0.0, budget, seed);
            // Softmax avec ratio valeur/poids et différentes températures
            evaluerConfig(inst, "Softmax (ratio, T=0.02)", ModeScore.RATIO, 0.02, budget, seed);
            evaluerConfig(inst, "Softmax (ratio, T=0.10)", ModeScore.RATIO, 0.10, budget, seed);
            evaluerConfig(inst, "Softmax (ratio, T=0.40)", ModeScore.RATIO, 0.40, budget, seed);
            // Softmax avec la valeur brute comme score de qualité
            evaluerConfig(inst, "Softmax (valeur, T=1.00)", ModeScore.VALEUR, 1.00, budget, seed);
        }
    }
}
```[cite: 4]

### Conseil pratique pour compiler et lancer en ligne de commande
Enregistrez chaque fichier sous le nom exact de sa classe publique (`Jalon1Uniforme.java`, `Jalon2Softmax.java`, `Jalon3Comparaison.java`), puis dans votre terminal :
```bash
javac Jalon1Uniforme.java && java Jalon1Uniforme
