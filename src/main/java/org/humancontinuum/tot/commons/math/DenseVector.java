package org.humancontinuum.tot.commons.math;

import java.util.Arrays;

import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

/**
 * An immutable dense vector of finite {@code float} values.
 * <p>
 * Used for embeddings and for model inputs and outputs. Every operation returns a new vector.
 * Values are never NaN or infinite, and the dimension is at least 1.
 * <p>
 * The arithmetic uses the JDK Vector API (SIMD). That API is an incubator module, so code that
 * loads this class must be compiled and run with {@code --add-modules jdk.incubator.vector}.
 * Dot products add up in {@code float} lanes using fused multiply-add, so the last digits can
 * differ from a plain scalar loop.
 */
public final class DenseVector {

    private static final VectorSpecies<Float> SPECIES = FloatVector.SPECIES_PREFERRED;

    private final float[] values;

    private DenseVector(float[] owned) {
        this.values = owned;
    }

    /** Creates a vector from the given values. The array is copied. */
    public static DenseVector of(float... values) {
        if (values == null) {
            throw new IllegalArgumentException("values must not be null");
        }
        return wrap(values.clone());
    }

    /** Creates a vector of the given dimension with every value 0. */
    public static DenseVector zeros(int dimension) {
        if (dimension < 1) {
            throw new IllegalArgumentException("dimension must be at least 1");
        }
        return wrap(new float[dimension]);
    }

    private static DenseVector wrap(float[] owned) {
        if (owned.length == 0) {
            throw new IllegalArgumentException("dimension must be at least 1");
        }
        for (int i = 0; i < owned.length; i++) {
            if (!Float.isFinite(owned[i])) {
                throw new IllegalArgumentException("value at index " + i + " is not finite");
            }
        }
        return new DenseVector(owned);
    }

    public int dimension() {
        return values.length;
    }

    public float get(int index) {
        return values[index];
    }

    /** Returns a copy of the values. */
    public float[] toArray() {
        return values.clone();
    }

    public double dot(DenseVector other) {
        requireSameDimension(other);
        float[] a = values;
        float[] b = other.values;
        int i = 0;
        int bound = SPECIES.loopBound(a.length);
        FloatVector acc = FloatVector.zero(SPECIES);
        for (; i < bound; i += SPECIES.length()) {
            FloatVector va = FloatVector.fromArray(SPECIES, a, i);
            FloatVector vb = FloatVector.fromArray(SPECIES, b, i);
            acc = va.fma(vb, acc);
        }
        double sum = acc.reduceLanes(VectorOperators.ADD);
        for (; i < a.length; i++) {
            sum += (double) a[i] * b[i];
        }
        return sum;
    }

    /** The Euclidean (L2) length. */
    public double norm() {
        return Math.sqrt(dot(this));
    }

    public DenseVector add(DenseVector other) {
        return combine(other, VectorOperators.ADD);
    }

    public DenseVector subtract(DenseVector other) {
        return combine(other, VectorOperators.SUB);
    }

    private DenseVector combine(DenseVector other, VectorOperators.Binary op) {
        requireSameDimension(other);
        float[] a = values;
        float[] b = other.values;
        float[] out = new float[a.length];
        int i = 0;
        int bound = SPECIES.loopBound(a.length);
        for (; i < bound; i += SPECIES.length()) {
            FloatVector va = FloatVector.fromArray(SPECIES, a, i);
            FloatVector vb = FloatVector.fromArray(SPECIES, b, i);
            va.lanewise(op, vb).intoArray(out, i);
        }
        for (; i < a.length; i++) {
            out[i] = op == VectorOperators.ADD ? a[i] + b[i] : a[i] - b[i];
        }
        return wrap(out);
    }

    public DenseVector scale(double factor) {
        float f = (float) factor;
        float[] a = values;
        float[] out = new float[a.length];
        int i = 0;
        int bound = SPECIES.loopBound(a.length);
        for (; i < bound; i += SPECIES.length()) {
            FloatVector.fromArray(SPECIES, a, i).mul(f).intoArray(out, i);
        }
        for (; i < a.length; i++) {
            out[i] = a[i] * f;
        }
        return wrap(out);
    }

    /**
     * Returns this vector scaled to length 1.
     *
     * @throws ArithmeticException if this is the zero vector
     */
    public DenseVector normalize() {
        double n = norm();
        if (n == 0) {
            throw new ArithmeticException("cannot normalize the zero vector");
        }
        return scale(1.0 / n);
    }

    /**
     * Cosine similarity, from -1 (opposite) to 1 (same direction).
     * Returns 0 if either vector is the zero vector, so empty inputs rank last in a search.
     */
    public double cosineSimilarity(DenseVector other) {
        requireSameDimension(other);
        double denominator = norm() * other.norm();
        if (denominator == 0) {
            return 0;
        }
        double cosine = dot(other) / denominator;
        return Math.max(-1.0, Math.min(1.0, cosine));
    }

    private void requireSameDimension(DenseVector other) {
        if (other == null) {
            throw new IllegalArgumentException("other must not be null");
        }
        if (other.values.length != values.length) {
            throw new IllegalArgumentException(
                    "dimension mismatch: " + values.length + " and " + other.values.length);
        }
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof DenseVector v && Arrays.equals(values, v.values));
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(values);
    }

    /** Prints only the dimension, so vectors derived from private text do not end up in logs. */
    @Override
    public String toString() {
        return "DenseVector[dimension=" + values.length + "]";
    }
}
