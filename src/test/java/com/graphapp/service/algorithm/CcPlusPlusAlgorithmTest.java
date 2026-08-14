package com.graphapp.service.algorithm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CcPlusPlusAlgorithmTest {

    // ── Test 1: Sanity — H is complete graph → CC++ ≈ classic SC ────────
    // When H = complete graph (all edges w=1), CC++ should produce a valid
    // 2-partition similar to standard spectral clustering.
    @Test
    void completeGraphHProducesValidPartition() {
        int n = 4;
        // G: square A-B-C-D with edges A-B, B-C, C-D, D-A (cycle)
        double[][] adjG = new double[n][n];
        adjG[0][1] = adjG[1][0] = 1; // A-B
        adjG[1][2] = adjG[2][1] = 1; // B-C
        adjG[2][3] = adjG[3][2] = 1; // C-D
        adjG[3][0] = adjG[0][3] = 1; // D-A

        // H: complete graph (all edges w=1)
        double[][] adjH = new double[n][n];
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++) {
                adjH[i][j] = adjH[j][i] = 1;
            }

        double[][] out = CcPlusPlusAlgorithm.run(adjG, adjH);
        double[] labels = out[0];

        // Should produce binary labels
        for (double l : labels) {
            assertTrue(l == 0 || l == 1, "Labels must be 0 or 1");
        }
        // Should produce exactly 2 clusters
        long count0 = 0, count1 = 0;
        for (double l : labels) { if (l == 0) count0++; else count1++; }
        assertTrue(count0 > 0 && count1 > 0, "Must have both clusters non-empty");
    }

    // ── Test 2: Symmetric block model — 4 vertices, 2 clear clusters ────
    // G: edges within clusters {A,B} and {C,D} (intra-cluster)
    // H: edges between clusters (inter-cluster)
    // Expected: labels separate {A,B} from {C,D}
    @Test
    void symmetricBlockModelSeparatesCorrectly() {
        int n = 4; // A=0, B=1, C=2, D=3
        double[][] adjG = new double[n][n];
        adjG[0][1] = adjG[1][0] = 1; // A-B (intra cluster 1)
        adjG[2][3] = adjG[3][2] = 1; // C-D (intra cluster 2)

        double[][] adjH = new double[n][n];
        adjH[0][2] = adjH[2][0] = 1; // A-C (inter)
        adjH[0][3] = adjH[3][0] = 1; // A-D (inter)
        adjH[1][2] = adjH[2][1] = 1; // B-C (inter)
        adjH[1][3] = adjH[3][1] = 1; // B-D (inter)

        double[][] out = CcPlusPlusAlgorithm.run(adjG, adjH);
        double[] labels = out[0];

        // A and B should be in same cluster, C and D in same cluster
        assertEquals(labels[0], labels[1], "A and B must be same cluster");
        assertEquals(labels[2], labels[3], "C and D must be same cluster");
        assertNotEquals(labels[0], labels[2], "Cluster 1 != Cluster 2");
    }

    // ── Test 3: Isolated vertex in G (degG=0) → no divide-by-zero ──────
    @Test
    void isolatedVertexInGDoesNotCauseError() {
        int n = 3; // A=0 connected to B=1, C=2 isolated
        double[][] adjG = new double[n][n];
        adjG[0][1] = adjG[1][0] = 1; // A-B

        double[][] adjH = new double[n][n];
        adjH[0][2] = adjH[2][0] = 1; // A-C (cannot-link)

        // Should not throw
        double[][] out = CcPlusPlusAlgorithm.run(adjG, adjH);
        assertNotNull(out);
        assertEquals(3, out[0].length);
        for (double l : out[0]) {
            assertTrue(l == 0 || l == 1);
        }
    }

    // ── Test 4: H is disconnected ───────────────────────────────────────
    @Test
    void disconnectedHStillProducesValidResult() {
        int n = 4;
        double[][] adjG = new double[n][n];
        adjG[0][1] = adjG[1][0] = 1; // A-B
        adjG[2][3] = adjG[3][2] = 1; // C-D

        // H: two disconnected edges A-C and B-D
        double[][] adjH = new double[n][n];
        adjH[0][2] = adjH[2][0] = 1; // A-C
        adjH[1][3] = adjH[3][1] = 1; // B-D

        double[][] out = CcPlusPlusAlgorithm.run(adjG, adjH);
        assertNotNull(out);
        assertEquals(4, out[0].length);
        for (double l : out[0]) {
            assertTrue(l == 0 || l == 1);
        }
        // Should produce 2 non-empty clusters
        long count0 = 0, count1 = 0;
        for (double l : out[0]) { if (l == 0) count0++; else count1++; }
        assertTrue(count0 > 0 && count1 > 0);
    }

    // ── Test 5: Fallback SC — no H → Fiedler vector of G ────────────────
    @Test
    void fallbackWithoutHUsesSpectralClustering() {
        int n = 4;
        double[][] adjG = new double[n][n];
        adjG[0][1] = adjG[1][0] = 1; // A-B
        adjG[2][3] = adjG[3][2] = 1; // C-D
        // Two disconnected components → should split into {A,B} and {C,D}

        double[][] out = CcPlusPlusAlgorithm.run(adjG, null);
        double[] labels = out[0];

        assertEquals(4, labels.length);
        assertEquals(labels[0], labels[1], "A and B same cluster (connected component)");
        assertEquals(labels[2], labels[3], "C and D same cluster (connected component)");
        assertNotEquals(labels[0], labels[2], "Different components → different clusters");
    }
}
