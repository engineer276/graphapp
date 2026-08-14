package com.graphapp.service.algorithm;

import org.apache.commons.math3.linear.Array2DRowRealMatrix;
import org.apache.commons.math3.linear.RealMatrix;
import org.apache.commons.math3.linear.CholeskyDecomposition;
import org.apache.commons.math3.linear.EigenDecomposition;
import org.apache.commons.math3.linear.LUDecomposition;

import java.util.*;
import java.util.stream.IntStream;

/**
 * CC++ constrained clustering using Signed Laplacian (Fabila Carrasco & Sun, ICML 2025).
 * Pure static utility — no Spring, easy to unit test.
 *
 * Input: adjacency matrices for G (must-link) and H (cannot-link), same vertex ordering.
 * Output: binary labels (0/1) + eigenvector f + best cut ratio.
 */
final class CcPlusPlusAlgorithm {

    private static final double EIGENVALUE_THRESHOLD = 1e-10;

    private CcPlusPlusAlgorithm() {}

    // ── Public API ──────────────────────────────────────────────────────

    /**
     * Run CC++ algorithm. Returns [labels(n), f(n), bestRatio(1), meta(3)].
     * meta = [c0, epsilon, v0] for CC++ path, [0, 0, -1] for SC fallback.
     * If H is null or has no edges, falls back to standard spectral clustering.
     */
    static double[][] run(double[][] adjG, double[][] adjH) {
        int n = adjG.length;
        if (n <= 1) {
            return new double[][]{new double[]{0}, new double[]{0}, new double[]{0}, new double[]{0, 0, -1}};
        }

        boolean hasH = adjH != null && hasAnyEdge(adjH);
        double[] f;
        double c0 = 0, epsilon = 0;
        int v0 = -1;

        if (hasH) {
            // Pre-compute metadata for steps display
            double[] degG = wdeg(adjG, n);
            double[] degH = wdeg(adjH, n);
            c0 = computeC0(degG, degH, n);
            v0 = findMaxDegreeVertex(degH, n);
            epsilon = 1e-4 * meanEdgeWeight(adjH, n);

            f = solveCcPlusPlus(adjG, adjH, n);
        } else {
            f = solveSpectralClustering(adjG, n);
        }

        // Sweep-set on original (unscaled) graphs
        int[] bestS = sweepSet(f, adjG, hasH ? adjH : null, n);
        double[] labels = new double[n];
        Arrays.fill(labels, 1.0); // default all to 1
        for (int v : bestS) labels[v] = 0.0; // prefix → cluster 0
        double bestRatio = computeBestRatio(f, adjG, hasH ? adjH : null, n);

        return new double[][]{labels, f, new double[]{bestRatio}, new double[]{c0, epsilon, v0}};
    }

    // ── CC++ core ───────────────────────────────────────────────────────

    private static double[] solveCcPlusPlus(double[][] adjG, double[][] adjH, int n) {
        double[] degG = wdeg(adjG, n);
        double[] degH = wdeg(adjH, n);

        // Step 1: scaling factor c0 = min(degH/degG) for degG > 0
        double c0 = computeC0(degG, degH, n);

        // Step 2: G-tilde — scale G, add self-loops to balance degree
        double[][] adjGTilde = buildGTilde(adjG, c0, degH, n);
        double[] degGTilde = wdeg(adjGTilde, n);

        // Step 3: signed Laplacian of H
        int v0 = findMaxDegreeVertex(degH, n);
        double meanEdgeH = meanEdgeWeight(adjH, n);
        double epsilon = 1e-4 * meanEdgeH;
        double[] degHPrime = degH.clone();
        degHPrime[v0] += 2 * epsilon;
        RealMatrix LHSigned = buildSignedLaplacianH(adjH, degHPrime, v0, epsilon, n);

        // Step 4: standard Laplacian of G-tilde
        RealMatrix LG = buildLaplacianG(adjGTilde, degGTilde, n);

        // Step 5: generalized eigenvalue via Cholesky
        return solveGeneralizedEigenvalue(LG, LHSigned, adjG, n);
    }

    // ── Fallback: Spectral Clustering ──────────────────────────────────

    private static double[] solveSpectralClustering(double[][] adjG, int n) {
        // First: try connected components via BFS (exact for disconnected graphs)
        int[] components = connectedComponents(adjG, n);
        int numComponents = 0;
        for (int c : components) numComponents = Math.max(numComponents, c + 1);

        if (numComponents >= 2) {
            // Disconnected: use component labels as Fiedler-like vector
            // Pick the 2 largest components, assign them 0 and 1
            return componentToFiedler(components, n);
        }

        // Connected: use true Fiedler vector
        double[] degG = wdeg(adjG, n);
        RealMatrix LG = buildLaplacianG(adjG, degG, n);
        EigenDecomposition eig = new EigenDecomposition(LG);
        double[] vals = eig.getRealEigenvalues();
        double[][] vecs = eig.getV().getData();

        // Fiedler vector: eigenvector for smallest positive eigenvalue
        int idx = findSmallestPositive(vals);
        if (idx < 0) return new double[n]; // all isolated → trivial
        return extractColumn(vecs, idx, n);
    }

    /** BFS to find connected components */
    private static int[] connectedComponents(double[][] adj, int n) {
        int[] comp = new int[n];
        Arrays.fill(comp, -1);
        int compId = 0;
        boolean[] visited = new boolean[n];

        for (int start = 0; start < n; start++) {
            if (visited[start]) continue;
            // BFS
            Queue<Integer> queue = new LinkedList<>();
            queue.add(start);
            visited[start] = true;
            comp[start] = compId;
            while (!queue.isEmpty()) {
                int v = queue.poll();
                for (int u = 0; u < n; u++) {
                    if (u != v && adj[v][u] > 0 && !visited[u]) {
                        visited[u] = true;
                        comp[u] = compId;
                        queue.add(u);
                    }
                }
            }
            compId++;
        }
        return comp;
    }

    /** Convert component labels to a Fiedler-like vector for sweep-set */
    private static double[] componentToFiedler(int[] components, int n) {
        // Find the two largest components
        Map<Integer, Integer> counts = new HashMap<>();
        for (int c : components) counts.merge(c, 1, Integer::sum);
        List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort((a, b) -> b.getValue() - a.getValue());

        int c0 = sorted.get(0).getKey();
        int c1 = sorted.size() > 1 ? sorted.get(1).getKey() : c0;

        double[] f = new double[n];
        for (int i = 0; i < n; i++) {
            f[i] = (components[i] == c0) ? 0.0 : 1.0;
        }
        return f;
    }

    // ── Step 1 ─────────────────────────────────────────────────────────

    static double computeC0(double[] degG, double[] degH, int n) {
        double min = Double.MAX_VALUE;
        for (int v = 0; v < n; v++) {
            if (degG[v] > 0) {
                min = Math.min(min, degH[v] / degG[v]);
            }
        }
        return min == Double.MAX_VALUE ? 1.0 : min;
    }

    // ── Step 2 ─────────────────────────────────────────────────────────

    private static double[][] buildGTilde(double[][] adjG, double c0, double[] degH, int n) {
        double[][] t = new double[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                t[i][j] = c0 * adjG[i][j];

        double[] degScaled = wdeg(t, n);
        for (int v = 0; v < n; v++) {
            if (degH[v] > degScaled[v]) {
                t[v][v] += (degH[v] - degScaled[v]) / 2.0;
            }
        }
        return t;
    }

    // ── Step 3: Signed Laplacian of H ──────────────────────────────────

    private static RealMatrix buildSignedLaplacianH(double[][] adjH, double[] degHPrime,
                                                     int v0, double epsilon, int n) {
        double[][] L = new double[n][n];
        for (int i = 0; i < n; i++) L[i][i] = 1.0;

        for (int v = 0; v < n; v++) {
            if (degHPrime[v] == 0) continue;
            for (int u = 0; u < n; u++) {
                if (u == v) continue;
                if (adjH[v][u] != 0) {
                    L[v][u] = -adjH[v][u] / degHPrime[v];
                }
            }
        }
        // Negative self-loop at v0: adds 2*eps/degH'[v0] to diagonal
        if (degHPrime[v0] > 0) {
            L[v0][v0] += 2 * epsilon / degHPrime[v0];
        }
        return new Array2DRowRealMatrix(L, false);
    }

    // ── Step 4: Standard Laplacian of G-tilde ───────────────────────────

    private static RealMatrix buildLaplacianG(double[][] adj, double[] deg, int n) {
        double[][] L = new double[n][n];
        for (int i = 0; i < n; i++) L[i][i] = 1.0;

        for (int v = 0; v < n; v++) {
            if (deg[v] == 0) continue;
            for (int u = 0; u < n; u++) {
                if (u == v) continue;
                if (adj[v][u] != 0) {
                    L[v][u] = -adj[v][u] / deg[v];
                }
            }
        }
        return new Array2DRowRealMatrix(L, false);
    }

    // ── Step 5: Generalized eigenvalue via Cholesky ─────────────────────

    private static double[] solveGeneralizedEigenvalue(RealMatrix LG, RealMatrix LHSigned,
                                                       double[][] adjG, int n) {
        try {
            CholeskyDecomposition cholesky = new CholeskyDecomposition(LHSigned);
            RealMatrix R = cholesky.getL(); // L in L*L^T = A

            // R^{-1} via LU decomposition
            RealMatrix Rinv = new LUDecomposition(R).getSolver().getInverse();
            RealMatrix RinvT = Rinv.transpose();
            RealMatrix A = RinvT.multiply(LG).multiply(Rinv);

            EigenDecomposition eig = new EigenDecomposition(A);
            double[] vals = eig.getRealEigenvalues();
            double[][] vecs = eig.getV().getData();

            int idx = findSmallestPositive(vals);
            if (idx < 0) return new double[n];

            double[] y = extractColumn(vecs, idx, n);
            return Rinv.operate(y); // f = R^{-1} * y
        } catch (Exception e) {
            // Cholesky fails (L_H_signed not SPD) → fall back to SC
            return solveSpectralClustering(adjG, n);
        }
    }

    // ── Step 6: Sweep-set ───────────────────────────────────────────────

    private static int[] sweepSet(double[] f, double[][] adjG, double[][] adjH, int n) {
        int[] order = IntStream.range(0, n).boxed()
                .sorted((a, b) -> Double.compare(f[a], f[b]))
                        .mapToInt(Integer::intValue).toArray();

        double bestRatio = Double.POSITIVE_INFINITY;
        int bestT = 0;

        for (int t = 1; t < n; t++) {
            double cutG = cutWeight(adjG, order, t, n);
            double cutH = adjH != null ? cutWeight(adjH, order, t, n) : 0;
            if (cutH <= 0) continue; // skip invalid partitions
            double ratio = cutG / cutH;
            if (ratio < bestRatio) {
                bestRatio = ratio;
                bestT = t;
            }
        }

        // If no valid partition found (all cutH <= 0), use cutG minimization
        if (bestT == 0) {
            bestRatio = Double.POSITIVE_INFINITY;
            for (int t = 1; t < n; t++) {
                double cutG = cutWeight(adjG, order, t, n);
                if (cutG < bestRatio) {
                    bestRatio = cutG;
                    bestT = t;
                }
            }
        }

        return Arrays.copyOf(order, bestT);
    }

    private static double computeBestRatio(double[] f, double[][] adjG, double[][] adjH, int n) {
        int[] order = IntStream.range(0, n).boxed()
                .sorted((a, b) -> Double.compare(f[a], f[b]))
                        .mapToInt(Integer::intValue).toArray();
        double best = Double.POSITIVE_INFINITY;
        for (int t = 1; t < n; t++) {
            double cutG = cutWeight(adjG, order, t, n);
            double cutH = adjH != null ? cutWeight(adjH, order, t, n) : 0;
            if (cutH <= 0) continue;
            best = Math.min(best, cutG / cutH);
        }
        return best == Double.POSITIVE_INFINITY ? 0 : best;
    }

    // ── Helpers ─────────────────────────────────────────────────────────

    private static double[] wdeg(double[][] adj, int n) {
        double[] deg = new double[n];
        for (int i = 0; i < n; i++) {
            double rowSum = 0;
            for (int j = 0; j < n; j++) rowSum += adj[i][j];
            deg[i] = rowSum + adj[i][i]; // self-loop double-counted
        }
        return deg;
    }

    private static double cutWeight(double[][] adj, int[] order, int t, int n) {
        double w = 0;
        for (int i = 0; i < t; i++) {
            int v = order[i];
            for (int j = t; j < n; j++) {
                int u = order[j];
                w += adj[v][u];
            }
        }
        return w;
    }

    private static double meanEdgeWeight(double[][] adj, int n) {
        double sum = 0; int count = 0;
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++)
                if (adj[i][j] > 0) { sum += adj[i][j]; count++; }
        return count > 0 ? sum / count : 1.0;
    }

    private static boolean hasAnyEdge(double[][] adj) {
        for (double[] row : adj)
            for (double v : row)
                if (v > 0) return true;
        return false;
    }

    private static int findSmallestPositive(double[] vals) {
        int idx = -1;
        for (int i = 0; i < vals.length; i++) {
            if (vals[i] > EIGENVALUE_THRESHOLD) {
                if (idx < 0 || vals[i] < vals[idx]) idx = i;
            }
        }
        return idx;
    }

    private static double[] extractColumn(double[][] vecs, int col, int n) {
        double[] col_arr = new double[n];
        for (int i = 0; i < n; i++) col_arr[i] = vecs[i][col];
        return col_arr;
    }

    private static int findMaxDegreeVertex(double[] deg, int n) {
        int max = 0;
        for (int i = 1; i < n; i++) {
            if (deg[i] > deg[max]) max = i;
        }
        return max;
    }

    // Needed for CcPlusPlusAlgorithmTest — package-private access
    static double[] wdeg(double[][] adj) {
        return wdeg(adj, adj.length);
    }
}
