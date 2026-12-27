package biomegraph.mod;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/**
 * A height map as a picture: water blue by depth, land coloured by height (green, brown, grey, then
 * white above the snow line), shaded as if lit from the north-west so slopes and spikes show, and a
 * black line where the relief changes.
 */
final class HeightImage {

    private static final String FORMAT = "png";
    private static final int SEA_LEVEL = 63;
    private static final int[] LAND_HEIGHTS = {63, 90, 130, 170, 210, 260};
    private static final int[][] LAND_COLOURS = {{70, 140, 60}, {120, 160, 70}, {150, 120, 80}, {130, 130, 130}, {200, 200, 205}, {255, 255, 255}};
    private static final int[] SHALLOW = {70, 130, 200};
    private static final int[] DEEP = {15, 40, 110};
    private static final int DEPTH_RANGE = 40;
    /** How strongly a height step between neighbours darkens or lights a pixel, per block of height per block of distance. */
    private static final double SHADE_PER_SLOPE = 0.35;
    private static final double MIN_SHADE = 0.45;
    private static final double MAX_SHADE = 1.35;
    private static final int BORDER_COLOUR = 0x000000;
    private static final int CHANNEL_MAX = 255;

    private HeightImage() {
    }

    /** {@code reliefs} gives each pixel's relief index, so borders can be drawn. */
    static void write(Path file, int[] heights, int[] reliefs, int size, int step) throws IOException {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        for (int row = 0; row < size; row++) {
            for (int column = 0; column < size; column++) {
                image.setRGB(column, row, pixel(heights, reliefs, size, step, column, row));
            }
        }
        Files.createDirectories(file.getParent());
        if (!ImageIO.write(image, FORMAT, file.toFile())) {
            throw new IOException("no image writer for " + FORMAT + " to write " + file);
        }
    }

    private static int pixel(int[] heights, int[] reliefs, int size, int step, int column, int row) {
        int index = row * size + column;
        if (isBorder(reliefs, size, column, row)) {
            return BORDER_COLOUR;
        }
        int height = heights[index];
        if (height < SEA_LEVEL) {
            return rgb(mix(SHALLOW, DEEP, Math.min(1.0, (SEA_LEVEL - height) / (double) DEPTH_RANGE)), 1);
        }
        return rgb(landColour(height), shade(heights, size, step, column, row));
    }

    private static boolean isBorder(int[] reliefs, int size, int column, int row) {
        int own = reliefs[row * size + column];
        boolean east = column + 1 < size && reliefs[row * size + column + 1] != own;
        boolean south = row + 1 < size && reliefs[(row + 1) * size + column] != own;
        return east || south;
    }

    private static int[] landColour(int height) {
        for (int band = 1; band < LAND_HEIGHTS.length; band++) {
            if (height < LAND_HEIGHTS[band]) {
                double along = (height - LAND_HEIGHTS[band - 1]) / (double) (LAND_HEIGHTS[band] - LAND_HEIGHTS[band - 1]);
                return mix(LAND_COLOURS[band - 1], LAND_COLOURS[band], along);
            }
        }
        return LAND_COLOURS[LAND_COLOURS.length - 1];
    }

    /** Lit from the north-west: slopes facing it, rising toward the south-east, are bright. */
    private static double shade(int[] heights, int size, int step, int column, int row) {
        int west = heights[row * size + Math.max(0, column - 1)];
        int north = heights[Math.max(0, row - 1) * size + column];
        int own = heights[row * size + column];
        double slope = ((own - west) + (own - north)) / (double) step;
        return Math.clamp(1 + slope * SHADE_PER_SLOPE, MIN_SHADE, MAX_SHADE);
    }

    private static int[] mix(int[] from, int[] to, double along) {
        int[] mixed = new int[from.length];
        for (int channel = 0; channel < from.length; channel++) {
            mixed[channel] = (int) Math.round(from[channel] + (to[channel] - from[channel]) * along);
        }
        return mixed;
    }

    private static int rgb(int[] colour, double shade) {
        int red = Math.clamp(Math.round(colour[0] * shade), 0, CHANNEL_MAX);
        int green = Math.clamp(Math.round(colour[1] * shade), 0, CHANNEL_MAX);
        int blue = Math.clamp(Math.round(colour[2] * shade), 0, CHANNEL_MAX);
        return (red << 16) | (green << 8) | blue;
    }
}
