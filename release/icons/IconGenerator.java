import java.awt.*;
import java.awt.font.GlyphVector;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Draws the Roam icon, a field notebook with its elastic band, in every format the platforms need.
 * Run from the project root, on macOS for the .icns: java release/icons/IconGenerator.java
 */
public class IconGenerator {
    // From RoamPalette in :core:designsystem.
    static final Color PAPER = new Color(0xF4EFE5), INK = new Color(0x27251F), CLAY = new Color(0xA66F50);
    static final Color NIGHT = new Color(0x151412), PARCHMENT = new Color(0xEAE4D8), CLAY_LIGHT = new Color(0xF0B48F);

    // In the 108-unit space of an Android adaptive icon, inside its 33-unit safe radius.
    static final Shape BOOK = new RoundRectangle2D.Double(34, 28, 40, 52, 9, 9);
    static final Shape BAND = new Rectangle2D.Double(65, 28, 3, 52);
    static Shape letter;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Font font = Font.createFont(Font.TRUETYPE_FONT,
            new File("core/designsystem/src/commonMain/composeResources/font/lora_semibold.ttf")).deriveFont(100f);
        GlyphVector glyph = font.createGlyphVector(new java.awt.font.FontRenderContext(null, true, true), "R");
        Rectangle2D box = glyph.getOutline().getBounds2D();
        double scale = 24 / box.getHeight();
        AffineTransform place = AffineTransform.getTranslateInstance(49.5, 54);
        place.scale(scale, scale);
        place.translate(-box.getCenterX(), -box.getCenterY());
        letter = place.createTransformedShape(glyph.getOutline());

        android();
        ios();
        desktop();
    }

    static void android() throws Exception {
        String res = "app/src/main/res/";
        write(res + "drawable/ic_launcher_foreground.xml", vector(
            path(BOOK, INK, false) + path(letter, PAPER, false) + path(BAND, CLAY, false)));
        // One colour, so the letter and band are cut out instead.
        Area cutout = new Area(BOOK);
        cutout.subtract(new Area(letter));
        cutout.subtract(new Area(BAND));
        write(res + "drawable/ic_launcher_monochrome.xml", vector(path(cutout, Color.BLACK, true)));

        Map<String, Integer> densities = Map.of("mdpi", 48, "hdpi", 72, "xhdpi", 96, "xxhdpi", 144, "xxxhdpi", 192);
        for (var density : densities.entrySet()) { // Android 7 has no adaptive icons
            int size = density.getValue();
            String directory = res + "mipmap-" + density.getKey() + "/";
            double inset = size / 24.0, side = size - 2 * inset;
            png(directory + "ic_launcher.png", draw(size, 72, new RoundRectangle2D.Double(inset, inset, side, side, side / 4, side / 4), PAPER, INK, PAPER, CLAY));
            png(directory + "ic_launcher_round.png", draw(size, 76, new Ellipse2D.Double(inset, inset, side, side), PAPER, INK, PAPER, CLAY));
        }
        png("release/icons/play-store-512.png", draw(512, 76, new Rectangle(512, 512), PAPER, INK, PAPER, CLAY));
    }

    static void ios() throws Exception {
        String set = "iosApp/Roam/Assets.xcassets/AppIcon.appiconset/";
        Shape full = new Rectangle(1024, 1024);
        // The App Store rejects icons with an alpha channel.
        png(set + "light.png", opaque(draw(1024, 76, full, PAPER, INK, PAPER, CLAY)));
        png(set + "dark.png", opaque(draw(1024, 76, full, NIGHT, PARCHMENT, NIGHT, CLAY)));
        png(set + "tinted.png", opaque(draw(1024, 76, full, Color.BLACK, Color.WHITE, Color.BLACK, Color.GRAY)));
    }

    static void desktop() throws Exception {
        // macOS draws the tile itself, on a fixed grid with a margin; Windows shows the image as it is.
        Path iconset = Files.createTempDirectory("roam").resolve("Roam.iconset");
        Files.createDirectory(iconset);
        for (int points : new int[] {16, 32, 128, 256, 512}) {
            png(iconset + "/icon_" + points + "x" + points + ".png", tile(points, 100 / 1024.0));
            png(iconset + "/icon_" + points + "x" + points + "@2x.png", tile(points * 2, 100 / 1024.0));
        }
        int exit = new ProcessBuilder("iconutil", "-c", "icns", iconset.toString(), "-o", "shared/icons/roam.icns")
            .inheritIO().start().waitFor();
        if (exit != 0) throw new IOException("iconutil failed");

        List<BufferedImage> sizes = new ArrayList<>();
        for (int size : new int[] {16, 20, 24, 32, 40, 48, 64, 128, 256}) sizes.add(tile(size, 0.02));
        ico("shared/icons/roam.ico", sizes);
        png("shared/src/desktopMain/resources/roam-icon.png", tile(256, 0.02));
    }

    static BufferedImage tile(int size, double margin) {
        double inset = size * margin, side = size - 2 * inset;
        return draw(size, 72 / (1 - 2 * margin), new RoundRectangle2D.Double(inset, inset, side, side, side * .45, side * .45), PAPER, INK, PAPER, CLAY);
    }

    /** Shows the middle [visible] units of the 108. */
    static BufferedImage draw(int size, double visible, Shape background, Color page, Color book, Color text, Color band) {
        int over = size <= 64 ? 8 : 2; // drawn larger and averaged down, for clean edges at small sizes
        BufferedImage large = new BufferedImage(size * over, size * over, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = large.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(over, over);
        g.setColor(page);
        g.fill(background);
        g.translate(size / 2.0, size / 2.0);
        g.scale(size / visible, size / visible);
        g.translate(-54, -54);
        g.setColor(book); g.fill(BOOK);
        g.setColor(text); g.fill(letter);
        g.setColor(band); g.fill(BAND);
        g.dispose();

        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            long a = 0, r = 0, gr = 0, b = 0;
            for (int dy = 0; dy < over; dy++) for (int dx = 0; dx < over; dx++) {
                int p = large.getRaster().getDataBuffer().getElem((y * over + dy) * size * over + x * over + dx);
                a += p >>> 24; r += p >> 16 & 255; gr += p >> 8 & 255; b += p & 255;
            }
            if (a == 0) continue;
            long half = a / 2;
            image.setRGB(x, y, (int) (a / (over * over)) << 24 | (int) Math.min(255, (r * 255 + half) / a) << 16
                | (int) Math.min(255, (gr * 255 + half) / a) << 8 | (int) Math.min(255, (b * 255 + half) / a));
        }
        return image;
    }

    static BufferedImage opaque(BufferedImage image) {
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return copy;
    }

    static void png(String path, BufferedImage image) throws IOException {
        Files.createDirectories(Path.of(path).getParent());
        ImageIO.write(image, "png", new File(path));
    }

    /** Small images as bitmaps, which every Windows tool reads, and the 256 px one as PNG. */
    static void ico(String path, List<BufferedImage> images) throws IOException {
        List<byte[]> data = new ArrayList<>();
        for (BufferedImage image : images) {
            int size = image.getWidth();
            if (size == 256) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                ImageIO.write(image, "png", out);
                data.add(out.toByteArray());
                continue;
            }
            int mask = (size + 31) / 32 * 4 * size;
            ByteBuffer bytes = ByteBuffer.allocate(40 + size * size * 4 + mask).order(ByteOrder.LITTLE_ENDIAN);
            bytes.putInt(40).putInt(size).putInt(size * 2).putShort((short) 1).putShort((short) 32);
            bytes.putInt(0).putInt(size * size * 4 + mask).putInt(0).putInt(0).putInt(0).putInt(0);
            for (int y = size - 1; y >= 0; y--) for (int x = 0; x < size; x++) bytes.putInt(image.getRGB(x, y));
            data.add(bytes.array());
        }
        ByteBuffer header = ByteBuffer.allocate(6 + 16 * images.size()).order(ByteOrder.LITTLE_ENDIAN);
        header.putShort((short) 0).putShort((short) 1).putShort((short) images.size());
        int offset = header.capacity();
        for (int i = 0; i < images.size(); i++) {
            byte size = (byte) images.get(i).getWidth(); // 256 is written as 0
            header.put(size).put(size).put((byte) 0).put((byte) 0).putShort((short) 1).putShort((short) 32);
            header.putInt(data.get(i).length).putInt(offset);
            offset += data.get(i).length;
        }
        try (OutputStream out = new FileOutputStream(path)) {
            out.write(header.array());
            for (byte[] image : data) out.write(image);
        }
    }

    static void write(String path, String text) throws IOException { Files.writeString(Path.of(path), text); }

    static String vector(String paths) {
        return """
            <?xml version="1.0" encoding="utf-8"?>
            <!-- Generated by release/icons/IconGenerator.java -->
            <vector xmlns:android="http://schemas.android.com/apk/res/android"
                android:width="108dp"
                android:height="108dp"
                android:viewportWidth="108"
                android:viewportHeight="108">
            """ + paths + "</vector>\n";
    }

    static String path(Shape shape, Color color, boolean evenOdd) {
        StringBuilder data = new StringBuilder();
        double[] c = new double[6];
        for (PathIterator i = shape.getPathIterator(null); !i.isDone(); i.next()) {
            int type = i.currentSegment(c);
            data.append("MLQCZ".charAt(type));
            int count = new int[] {2, 2, 4, 6, 0}[type];
            for (int n = 0; n < count; n++) data.append(n > 0 ? "," : "").append(Math.round(c[n] * 100) / 100.0);
        }
        return "    <path\n        android:fillColor=\"#%06X\"\n".formatted(color.getRGB() & 0xFFFFFF)
            + (evenOdd ? "        android:fillType=\"evenOdd\"\n" : "")
            + "        android:pathData=\"" + data + "\" />\n";
    }
}
