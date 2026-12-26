package classman.diagram.common.render;

import classman.model.v001.shared.FontFamily_V001;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

/** The fonts which Specman ships, loaded from the class path and registered so that Java2D and the SVG renderers find
 * them by name. Roboto is the font of a diagram unless an element asks for another. */
public final class DiagramFonts {
    private static final int BOLD = 1;
    private static final int ITALIC = 2;
    private static final int STYLES = 4;

    /** For each family its four fonts, indexed by the sum of the flags BOLD and ITALIC. */
    private static final Map<FontFamily_V001, Font[]> FONTS = new EnumMap<>(FontFamily_V001.class);

    static {
        load(FontFamily_V001.SITKA, "fonts/sitka/SitkaDisplay", "", "-Bold", "-Italic", "-BoldItalic");
        load(FontFamily_V001.ROBOTO, "fonts/roboto/Roboto", "-Regular", "-Bold", "-Italic", "-BoldItalic");
        load(FontFamily_V001.COURIER, "fonts/courierprime/CourierPrime", "", "-Bold", "-Italic", "-BoldItalic");
        load(FontFamily_V001.COMIC, "fonts/comicneue/ComicNeue", "", "-Bold", "-Italic", "-BoldItalic");
    }

    private DiagramFonts() {
    }

    public static Font plain(float size) {
        return plain(TextFont.DEFAULT.family, size);
    }

    public static Font bold(float size) {
        return bold(TextFont.DEFAULT.family, size);
    }

    public static Font plain(FontFamily_V001 family, float size) {
        return of(family, false, false, size);
    }

    public static Font bold(FontFamily_V001 family, float size) {
        return of(family, true, false, size);
    }

    /** @return the font of the family in the style, in the size */
    public static Font of(FontFamily_V001 family, boolean isBold, boolean isItalic, float size) {
        int style = (isBold ? BOLD : 0) + (isItalic ? ITALIC : 0);
        return FONTS.get(family)[style].deriveFont(size);
    }

    /** @param base the path of the font files without the style suffix and the extension; the suffixes are the endings
     * of the file names of the plain, bold, italic and bold italic font */
    private static void load(FontFamily_V001 family, String base, String plainSuffix, String boldSuffix,
                             String italicSuffix, String boldItalicSuffix) {
        Font[] fonts = new Font[STYLES];
        fonts[0] = load(base + plainSuffix + ".ttf");
        fonts[BOLD] = load(base + boldSuffix + ".ttf");
        fonts[ITALIC] = load(base + italicSuffix + ".ttf");
        fonts[BOLD + ITALIC] = load(base + boldItalicSuffix + ".ttf");
        FONTS.put(family, fonts);
    }

    private static Font load(String resource) {
        try (InputStream stream = DiagramFonts.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalStateException("The font file " + resource + " is missing");
            }
            Font font = Font.createFont(Font.TRUETYPE_FONT, stream);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font;
        } catch (FontFormatException | IOException e) {
            throw new IllegalStateException("The font file " + resource + " can't be loaded", e);
        }
    }
}
