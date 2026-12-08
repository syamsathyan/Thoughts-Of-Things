package org.humancontinuum.tot.commons.math;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Random;

import org.junit.Test;

import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorSpecies;

public class DenseVectorTest {

    /** Sizes below, at, just above and well above typical SIMD lane counts (4, 8, 16). */
    private static final int[] DIMENSIONS = {1, 2, 3, 4, 5, 7, 8, 9, 15, 16, 17, 31, 32, 33, 100, 384, 1000, 4097};

    private static float[] random(Random r, int n) {
        float[] v = new float[n];
        for (int i = 0; i < n; i++) {
            v[i] = r.nextFloat() * 2 - 1;
        }
        return v;
    }

    // ---- the incubator module itself ----

    @Test
    public void incubatorModuleIsPresentAtRuntime() {
        assertTrue("run with --add-modules jdk.incubator.vector",
                ModuleLayer.boot().findModule("jdk.incubator.vector").isPresent());
    }

    @Test
    public void preferredSpeciesIsASaneFloatSpecies() {
        VectorSpecies<Float> species = FloatVector.SPECIES_PREFERRED;
        System.out.println("Vector API preferred float species: " + species
                + " (" + species.length() + " lanes, " + species.vectorBitSize() + " bits)");
        assertTrue(species.length() >= 1);
        assertEquals(species.vectorBitSize(), species.length() * Float.SIZE);
        assertEquals("lane count must be a power of two", 0, species.length() & (species.length() - 1));
    }

    @Test
    public void simdFmaAndReduceMatchScalarOnTheRawApi() {
        VectorSpecies<Float> species = FloatVector.SPECIES_PREFERRED;
        int n = species.length();
        float[] a = new float[n];
        float[] b = new float[n];
        double expected = 0;
        for (int i = 0; i < n; i++) {
            a[i] = i + 1;
            b[i] = 2;
            expected += a[i] * b[i];
        }
        FloatVector acc = FloatVector.fromArray(species, a, 0).fma(FloatVector.fromArray(species, b, 0),
                FloatVector.zero(species));
        assertEquals(expected, acc.reduceLanes(jdk.incubator.vector.VectorOperators.ADD), 0.0);
    }

    // ---- SIMD results against a scalar reference ----

    @Test
    public void dotMatchesScalarReferenceForAllDimensions() {
        Random r = new Random(1);
        for (int n : DIMENSIONS) {
            float[] x = random(r, n);
            float[] y = random(r, n);
            double expected = 0;
            for (int i = 0; i < n; i++) {
                expected += (double) x[i] * y[i];
            }
            double actual = DenseVector.of(x).dot(DenseVector.of(y));
            assertEquals("n=" + n, expected, actual, 1e-4 + 1e-5 * n);
        }
    }

    @Test
    public void normMatchesScalarReference() {
        Random r = new Random(2);
        for (int n : DIMENSIONS) {
            float[] x = random(r, n);
            double sum = 0;
            for (float f : x) {
                sum += (double) f * f;
            }
            assertEquals("n=" + n, Math.sqrt(sum), DenseVector.of(x).norm(), 1e-4 + 1e-5 * n);
        }
    }

    @Test
    public void addSubtractScaleAreExactlyTheScalarResult() {
        Random r = new Random(3);
        for (int n : DIMENSIONS) {
            float[] x = random(r, n);
            float[] y = random(r, n);
            DenseVector vx = DenseVector.of(x);
            DenseVector vy = DenseVector.of(y);
            float[] sum = vx.add(vy).toArray();
            float[] dif = vx.subtract(vy).toArray();
            float[] sca = vx.scale(2.5).toArray();
            for (int i = 0; i < n; i++) {
                assertEquals("add n=" + n + " i=" + i, x[i] + y[i], sum[i], 0f);
                assertEquals("subtract n=" + n + " i=" + i, x[i] - y[i], dif[i], 0f);
                assertEquals("scale n=" + n + " i=" + i, x[i] * 2.5f, sca[i], 0f);
            }
        }
    }

    @Test
    public void cosineSimilarityMatchesScalarReference() {
        Random r = new Random(4);
        for (int n : DIMENSIONS) {
            float[] x = random(r, n);
            float[] y = random(r, n);
            double dot = 0, nx = 0, ny = 0;
            for (int i = 0; i < n; i++) {
                dot += (double) x[i] * y[i];
                nx += (double) x[i] * x[i];
                ny += (double) y[i] * y[i];
            }
            double expected = dot / Math.sqrt(nx * ny);
            assertEquals("n=" + n, expected, DenseVector.of(x).cosineSimilarity(DenseVector.of(y)), 1e-4);
        }
    }

    // ---- known answers ----

    @Test
    public void knownDotProduct() {
        assertEquals(32.0, DenseVector.of(1, 2, 3).dot(DenseVector.of(4, 5, 6)), 0.0);
    }

    @Test
    public void cosineOfSameOppositeAndOrthogonalVectors() {
        DenseVector v = DenseVector.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
        assertEquals(1.0, v.cosineSimilarity(v), 1e-6);
        assertEquals(-1.0, v.cosineSimilarity(v.scale(-3)), 1e-6);
        assertEquals(0.0, DenseVector.of(1, 0).cosineSimilarity(DenseVector.of(0, 1)), 1e-9);
    }

    @Test
    public void cosineWithZeroVectorIsZero() {
        assertEquals(0.0, DenseVector.zeros(5).cosineSimilarity(DenseVector.of(1, 2, 3, 4, 5)), 0.0);
        assertEquals(0.0, DenseVector.of(1, 2, 3, 4, 5).cosineSimilarity(DenseVector.zeros(5)), 0.0);
    }

    @Test
    public void cosineIsClampedToMinusOneAndOne() {
        Random r = new Random(5);
        for (int n : DIMENSIONS) {
            DenseVector v = DenseVector.of(random(r, n));
            double c = v.cosineSimilarity(v.scale(7));
            assertTrue("n=" + n + " c=" + c, c <= 1.0 && c >= -1.0);
        }
    }

    @Test
    public void normalizeGivesUnitLength() {
        Random r = new Random(6);
        for (int n : DIMENSIONS) {
            assertEquals("n=" + n, 1.0, DenseVector.of(random(r, n)).normalize().norm(), 1e-5);
        }
    }

    @Test(expected = ArithmeticException.class)
    public void normalizeZeroVectorThrows() {
        DenseVector.zeros(4).normalize();
    }

    // ---- validation ----

    @Test
    public void rejectsNaNInfinityAndEmpty() {
        assertRejected(() -> DenseVector.of(1f, Float.NaN));
        assertRejected(() -> DenseVector.of(Float.POSITIVE_INFINITY));
        assertRejected(() -> DenseVector.of(Float.NEGATIVE_INFINITY, 1f));
        assertRejected(() -> DenseVector.of());
        assertRejected(() -> DenseVector.of((float[]) null));
        assertRejected(() -> DenseVector.zeros(0));
        assertRejected(() -> DenseVector.zeros(-1));
    }

    @Test
    public void rejectsDimensionMismatchAndNull() {
        DenseVector a = DenseVector.of(1, 2, 3);
        DenseVector b = DenseVector.of(1, 2);
        assertRejected(() -> a.dot(b));
        assertRejected(() -> a.add(b));
        assertRejected(() -> a.subtract(b));
        assertRejected(() -> a.cosineSimilarity(b));
        assertRejected(() -> a.dot(null));
    }

    @Test
    public void resultsThatOverflowAreRejectedInsteadOfBecomingInfinite() {
        float max = Float.MAX_VALUE;
        for (int n : new int[]{1, 9, 100}) {
            float[] big = new float[n];
            java.util.Arrays.fill(big, max);
            DenseVector v = DenseVector.of(big);
            assertRejected(() -> v.add(v));
            assertRejected(() -> v.scale(2));
        }
    }

    // ---- immutability and object contract ----

    @Test
    public void ofCopiesTheInputArray() {
        float[] source = {1, 2, 3};
        DenseVector v = DenseVector.of(source);
        source[0] = 99;
        assertEquals(1f, v.get(0), 0f);
    }

    @Test
    public void toArrayReturnsACopy() {
        DenseVector v = DenseVector.of(1, 2, 3);
        float[] out = v.toArray();
        out[0] = 99;
        assertEquals(1f, v.get(0), 0f);
        assertNotSame(out, v.toArray());
    }

    @Test
    public void operationsDoNotChangeTheOperands() {
        DenseVector a = DenseVector.of(1, 2, 3, 4, 5, 6, 7, 8, 9);
        DenseVector b = DenseVector.of(9, 8, 7, 6, 5, 4, 3, 2, 1);
        a.add(b);
        a.subtract(b);
        a.scale(3);
        a.normalize();
        assertArrayEquals(new float[]{1, 2, 3, 4, 5, 6, 7, 8, 9}, a.toArray(), 0f);
        assertArrayEquals(new float[]{9, 8, 7, 6, 5, 4, 3, 2, 1}, b.toArray(), 0f);
    }

    @Test
    public void equalsHashCodeAndToString() {
        DenseVector a = DenseVector.of(1, 2, 3);
        DenseVector b = DenseVector.of(1, 2, 3);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, DenseVector.of(1, 2, 4));
        assertNotEquals(a, DenseVector.of(1, 2));
        assertFalse(a.equals(null));
        assertEquals("DenseVector[dimension=3]", a.toString());
        assertEquals(3, a.dimension());
    }

    private static void assertRejected(Runnable action) {
        try {
            action.run();
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }
}
