package biomegraph.builder;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import javax.imageio.ImageIO;

import biomegraph.graph.BiomeId;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;
import biomegraph.warp.CellRaster;

/**
 * A PNG of a bent raster, one pixel per quart, north up: each biome its own colour (oceans in blues),
 * the endless border beyond the map darker. For judging by eye whether hexagons still show.
 */
final class BentMapImage {

    private static final String FORMAT = "png";
    private static final String OCEAN_WORD = "ocean";
    /** Successive hues a golden angle apart, so neighbours in graph order differ. */
    private static final float GOLDEN_TURN = 0.618034f;
    private static final float OCEAN_HUE = 0.6f;
    private static final float OCEAN_HUE_SPREAD = 0.08f;
    private static final float[] SATURATIONS = {0.75f, 0.5f, 0.9f};
    private static final float[] BRIGHTNESSES = {0.85f, 0.65f, 0.95f};
    private static final float BORDER_DARKENING = 0.55f;
    /** Centres the ocean hue spread on the ocean hue. */
    private static final float HALF = 0.5f;

    private BentMapImage() {
    }

    static void write(HexGraph graph, WorldLayout layout, CellRaster raster, Path file) throws IOException {
        int[] colourOfCell = colourOfCell(graph, layout);
        BufferedImage image = new BufferedImage(raster.widthQuarts(), raster.depthQuarts(), BufferedImage.TYPE_INT_RGB);
        for (int row = 0; row < raster.depthQuarts(); row++) {
            paintRow(raster, colourOfCell, image, row);
        }
        if (!ImageIO.write(image, FORMAT, file.toFile())) {
            throw new IllegalStateException("no " + FORMAT + " writer in this Java runtime");
        }
    }

    private static void paintRow(CellRaster raster, int[] colourOfCell, BufferedImage image, int row) {
        for (int column = 0; column < raster.widthQuarts(); column++) {
            int colour = colourOfCell[raster.cellOfQuart(column, row)];
            image.setRGB(column, row, raster.isInsideMapAtQuart(column, row) ? colour : darker(colour));
        }
    }

    private static int[] colourOfCell(HexGraph graph, WorldLayout layout) {
        List<BiomeId> biomes = layout.biomeByCell();
        int[] colours = new int[biomes.size()];
        for (int cell = 0; cell < colours.length; cell++) {
            colours[cell] = colourOf(graph, biomes.get(cell));
        }
        return colours;
    }

    private static int colourOf(HexGraph graph, BiomeId biome) {
        int index = graph.position(biome).orElseThrow(() -> new IllegalArgumentException(biome + " is not in the graph"));
        float saturation = SATURATIONS[index % SATURATIONS.length];
        float brightness = BRIGHTNESSES[(index / SATURATIONS.length) % BRIGHTNESSES.length];
        if (biome.path().contains(OCEAN_WORD)) {
            float hue = OCEAN_HUE + OCEAN_HUE_SPREAD * ((index * GOLDEN_TURN) % 1f - HALF);
            return Color.HSBtoRGB(hue, saturation, brightness);
        }
        return Color.HSBtoRGB((index * GOLDEN_TURN) % 1f, saturation, brightness);
    }

    private static int darker(int colour) {
        Color original = new Color(colour);
        return new Color((int) (original.getRed() * BORDER_DARKENING), (int) (original.getGreen() * BORDER_DARKENING),
            (int) (original.getBlue() * BORDER_DARKENING)).getRGB();
    }
}
