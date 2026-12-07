package org.humancontinuum.tot.commons.ai.nn;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MatrixTest {

    private static final double EPS = 1e-9;

    private static Matrix of(double[][] values) {
        Matrix m = new Matrix(values.length, values[0].length);
        for (int i = 0; i < values.length; i++) {
            m.data[i] = values[i].clone();
        }
        return m;
    }

    @Test
    public void constructorSetsShapeAndRandomRange() {
        Matrix m = new Matrix(3, 4);
        assertEquals(3, m.rows);
        assertEquals(4, m.cols);
        for (double[] row : m.data) {
            for (double v : row) {
                assertTrue(v >= -1 && v < 1);
            }
        }
    }

    @Test
    public void fromArrayCreatesColumnVector() {
        Matrix m = Matrix.fromArray(new double[]{1, 2, 3});
        assertEquals(3, m.rows);
        assertEquals(1, m.cols);
        assertEquals(Arrays.asList(1.0, 2.0, 3.0), m.toArray());
    }

    @Test
    public void toArrayIsRowMajor() {
        Matrix m = of(new double[][]{{1, 2}, {3, 4}});
        assertEquals(Arrays.asList(1.0, 2.0, 3.0, 4.0), m.toArray());
    }

    @Test
    public void addScalarIntAndDouble() {
        Matrix m = of(new double[][]{{1, 2}});
        m.add(2);
        assertEquals(Arrays.asList(3.0, 4.0), m.toArray());
        m.add(0.5);
        assertEquals(Arrays.asList(3.5, 4.5), m.toArray());
    }

    @Test
    public void addMatrixElementWise() {
        Matrix a = of(new double[][]{{1, 2}, {3, 4}});
        a.add(of(new double[][]{{10, 20}, {30, 40}}));
        assertEquals(Arrays.asList(11.0, 22.0, 33.0, 44.0), a.toArray());
    }

    @Test
    public void addMatrixWithShapeMismatchLeavesDataUnchanged() {
        Matrix a = of(new double[][]{{1, 2}});
        a.add(of(new double[][]{{1}, {2}}));
        assertEquals(Arrays.asList(1.0, 2.0), a.toArray());
    }

    @Test
    public void subtractReturnsNewMatrix() {
        Matrix a = of(new double[][]{{5, 5}});
        Matrix b = of(new double[][]{{2, 3}});
        Matrix r = Matrix.subtract(a, b);
        assertEquals(Arrays.asList(3.0, 2.0), r.toArray());
        assertEquals(Arrays.asList(5.0, 5.0), a.toArray());
    }

    @Test
    public void transposeSwapsShape() {
        Matrix a = of(new double[][]{{1, 2, 3}, {4, 5, 6}});
        Matrix t = Matrix.transpose(a);
        assertEquals(3, t.rows);
        assertEquals(2, t.cols);
        assertEquals(Arrays.asList(1.0, 4.0, 2.0, 5.0, 3.0, 6.0), t.toArray());
    }

    @Test
    public void staticMultiplyIsMatrixProduct() {
        Matrix a = of(new double[][]{{1, 2}, {3, 4}});
        Matrix b = of(new double[][]{{5, 6}, {7, 8}});
        Matrix r = Matrix.multiply(a, b);
        assertEquals(Arrays.asList(19.0, 22.0, 43.0, 50.0), r.toArray());
    }

    @Test
    public void staticMultiplyNonSquareShape() {
        Matrix r = Matrix.multiply(new Matrix(2, 3), new Matrix(3, 4));
        assertEquals(2, r.rows);
        assertEquals(4, r.cols);
    }

    @Test
    public void instanceMultiplyIsElementWise() {
        Matrix a = of(new double[][]{{1, 2}, {3, 4}});
        a.multiply(of(new double[][]{{2, 2}, {3, 3}}));
        assertEquals(Arrays.asList(2.0, 4.0, 9.0, 12.0), a.toArray());
    }

    @Test
    public void multiplyByScalar() {
        Matrix a = of(new double[][]{{1, -2}});
        a.multiply(3.0);
        assertEquals(Arrays.asList(3.0, -6.0), a.toArray());
    }

    @Test
    public void sigmoidMapsIntoUnitInterval() {
        Matrix a = of(new double[][]{{0, 100, -100}});
        a.sigmoid();
        assertEquals(0.5, a.data[0][0], EPS);
        assertEquals(1.0, a.data[0][1], 1e-6);
        assertEquals(0.0, a.data[0][2], 1e-6);
    }

    @Test
    public void dsigmoidIsXTimesOneMinusXAndDoesNotMutate() {
        Matrix a = of(new double[][]{{0.5, 0.0, 1.0}});
        Matrix d = a.dsigmoid();
        assertEquals(0.25, d.data[0][0], EPS);
        assertEquals(0.0, d.data[0][1], EPS);
        assertEquals(0.0, d.data[0][2], EPS);
        assertEquals(0.5, a.data[0][0], EPS);
    }
}
