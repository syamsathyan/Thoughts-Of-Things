package org.humancontinuum.tot.commons.ai.nn;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class NNTest {

    /**
     * Max allowed distance between prediction and target. Measured worst case over 200 runs
     * with l_rate=0.1 and 50000 epochs was about 0.03, so 0.2 leaves a wide margin.
     */
    private static final double TOLERANCE = 0.2;

    @Test(timeout = 30000)
    public void testXOR() {
        double[][] X = {
                {0, 0},
                {1, 0},
                {0, 1},
                {1, 1}
        };
        double[][] Y = {
                {0}, {1}, {1}, {0}
        };
        NeuralNetwork nn = new NeuralNetwork(2, 10, 1);
        // The default rate (0.01) converges too slowly for a reliable assertion at 50000 epochs.
        nn.l_rate = 0.1;
        nn.fit(X, Y, 50000);

        for (int i = 0; i < X.length; i++) {
            List<Double> output = nn.predict(X[i]);
            System.out.println(java.util.Arrays.toString(X[i]) + " -> " + output);
            assertEquals("one output node", 1, output.size());
            double p = output.get(0);
            assertTrue("output in (0,1): " + p, p > 0 && p < 1);
            assertEquals("XOR" + java.util.Arrays.toString(X[i]), Y[i][0], p, TOLERANCE);
        }
    }
}
