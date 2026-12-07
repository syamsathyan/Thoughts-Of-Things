package org.humancontinuum.tot.commons.ai.nn;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class NeuralNetworkTest {

    @Test
    public void predictReturnsOneValueInUnitIntervalPerOutputNode() {
        NeuralNetwork nn = new NeuralNetwork(3, 5, 2);
        List<Double> out = nn.predict(new double[]{0.1, 0.5, -0.3});
        assertEquals(2, out.size());
        for (double v : out) {
            assertTrue(v > 0 && v < 1);
        }
    }

    @Test
    public void predictIsDeterministicWithoutTraining() {
        NeuralNetwork nn = new NeuralNetwork(2, 4, 1);
        double[] x = {1, 0};
        assertEquals(nn.predict(x), nn.predict(x));
    }

    @Test
    public void networkShapesMatchConstructorArguments() {
        NeuralNetwork nn = new NeuralNetwork(2, 7, 3);
        assertEquals(7, nn.weights_ih.rows);
        assertEquals(2, nn.weights_ih.cols);
        assertEquals(3, nn.weights_ho.rows);
        assertEquals(7, nn.weights_ho.cols);
        assertEquals(7, nn.bias_h.rows);
        assertEquals(3, nn.bias_o.rows);
    }

    @Test
    public void trainChangesWeights() {
        NeuralNetwork nn = new NeuralNetwork(2, 3, 1);
        double before = nn.weights_ho.data[0][0];
        nn.train(new double[]{1, 1}, new double[]{1});
        assertNotEquals(before, nn.weights_ho.data[0][0], 0.0);
    }

    @Test
    public void repeatedTrainingMovesOutputTowardTarget() {
        NeuralNetwork nn = new NeuralNetwork(2, 4, 1);
        nn.l_rate = 0.5;
        double[] x = {1, 0};
        double target = 1.0;
        double before = Math.abs(target - nn.predict(x).get(0));
        for (int i = 0; i < 2000; i++) {
            nn.train(x, new double[]{target});
        }
        double after = Math.abs(target - nn.predict(x).get(0));
        assertTrue("error should shrink: " + before + " -> " + after, after < before);
    }

    @Test
    public void fitRunsOnSmallDataset() {
        NeuralNetwork nn = new NeuralNetwork(2, 3, 1);
        double[][] X = {{0, 0}, {1, 1}};
        double[][] Y = {{0}, {1}};
        nn.fit(X, Y, 100);
        assertEquals(1, nn.predict(new double[]{0, 1}).size());
    }
}
