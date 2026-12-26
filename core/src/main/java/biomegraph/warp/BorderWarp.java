package biomegraph.warp;

import java.util.SplittableRandom;

/**
 * Bends hex borders with a smooth displacement that neither stretches nor squeezes: a sum of plane
 * waves {@code a * n * sin(k.P + phase)} with {@code n} perpendicular to {@code k}, so every wave has
 * zero divergence. A point is carried along this field for one unit of time (fourth-order Runge-Kutta);
 * such a flow keeps every area and can never fold the map, so regions keep their size and neighbours.
 * Wavelengths are spread log-uniformly between the shortest and longest, so both large bends and fine
 * roughness show.
 */
final class BorderWarp {

    /** Keeps the bend's draws apart from the generator's, which use the same player seed. */
    private static final long SEED_SALT = 0x51AF_2D07_9C3B_E4A1L;
    private static final double TURN = 2 * Math.PI;
    private static final double HALF = 0.5;
    private static final double RUNGE_KUTTA_WEIGHT_SUM = 6;

    private final double[] waveNumberX;
    private final double[] waveNumberZ;
    private final double[] directionX;
    private final double[] directionZ;
    private final double[] amplitude;
    private final double[] phase;
    private final int flowSteps;
    private final double maximumDisplacementBlocks;

    private BorderWarp(SplittableRandom random, double strength, WarpSettings settings) {
        int waveCount = settings.waveCount();
        this.waveNumberX = new double[waveCount];
        this.waveNumberZ = new double[waveCount];
        this.directionX = new double[waveCount];
        this.directionZ = new double[waveCount];
        this.amplitude = new double[waveCount];
        this.phase = new double[waveCount];
        this.flowSteps = settings.flowSteps();
        double total = 0;
        for (int wave = 0; wave < waveCount; wave++) {
            total += drawWave(wave, random, strength, settings);
        }
        this.maximumDisplacementBlocks = total;
    }

    static BorderWarp of(long seed, double strength, WarpSettings settings) {
        SettingRules.requireFiniteNonNegative("the bend strength", strength);
        return new BorderWarp(new SplittableRandom(seed ^ SEED_SALT), strength, settings);
    }

    /** Draws wave {@code wave}; returns its amplitude, which bounds how far it can move a point in one unit of time. */
    private double drawWave(int wave, SplittableRandom random, double strength, WarpSettings settings) {
        double logShortest = StrictMath.log(settings.shortestWavelengthBlocks());
        double logLongest = StrictMath.log(settings.longestWavelengthBlocks());
        double wavelength = StrictMath.exp(logShortest + random.nextDouble() * (logLongest - logShortest));
        double angle = random.nextDouble() * TURN;
        double waveNumber = TURN / wavelength;
        waveNumberX[wave] = waveNumber * StrictMath.cos(angle);
        waveNumberZ[wave] = waveNumber * StrictMath.sin(angle);
        directionX[wave] = -StrictMath.sin(angle);
        directionZ[wave] = StrictMath.cos(angle);
        amplitude[wave] = strength * StrictMath.pow(wavelength / settings.longestWavelengthBlocks(), settings.roughness());
        phase[wave] = random.nextDouble() * TURN;
        return amplitude[wave];
    }

    /** No point moves farther than this: the sum of the wave amplitudes. */
    double maximumDisplacementBlocks() {
        return maximumDisplacementBlocks;
    }

    BentPoint bentPoint(double blockX, double blockZ) {
        if (maximumDisplacementBlocks == 0) {
            return new BentPoint(blockX, blockZ);
        }
        double[] point = {blockX, blockZ};
        double[] scratch = new double[2];
        double stepLength = 1.0 / flowSteps;
        for (int step = 0; step < flowSteps; step++) {
            rungeKuttaStep(stepLength, point, scratch);
        }
        return new BentPoint(point[0], point[1]);
    }

    /** One fourth-order Runge-Kutta step of the flow, moving {@code point} in place; {@code field} is scratch. */
    private void rungeKuttaStep(double stepLength, double[] point, double[] field) {
        double startX = point[0];
        double startZ = point[1];
        fieldAt(startX, startZ, field);
        double firstX = field[0];
        double firstZ = field[1];
        fieldAt(startX + HALF * stepLength * firstX, startZ + HALF * stepLength * firstZ, field);
        double secondX = field[0];
        double secondZ = field[1];
        fieldAt(startX + HALF * stepLength * secondX, startZ + HALF * stepLength * secondZ, field);
        double thirdX = field[0];
        double thirdZ = field[1];
        fieldAt(startX + stepLength * thirdX, startZ + stepLength * thirdZ, field);
        point[0] = startX + stepLength / RUNGE_KUTTA_WEIGHT_SUM * (firstX + 2 * secondX + 2 * thirdX + field[0]);
        point[1] = startZ + stepLength / RUNGE_KUTTA_WEIGHT_SUM * (firstZ + 2 * secondZ + 2 * thirdZ + field[1]);
    }

    private void fieldAt(double blockX, double blockZ, double[] field) {
        double fieldX = 0;
        double fieldZ = 0;
        for (int wave = 0; wave < amplitude.length; wave++) {
            double value = waveValue(wave, blockX, blockZ);
            fieldX += value * directionX[wave];
            fieldZ += value * directionZ[wave];
        }
        field[0] = fieldX;
        field[1] = fieldZ;
    }

    private double waveValue(int wave, double blockX, double blockZ) {
        return amplitude[wave] * DeterministicSine.sin(waveNumberX[wave] * blockX + waveNumberZ[wave] * blockZ + phase[wave]);
    }
}
