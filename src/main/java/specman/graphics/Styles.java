package specman.graphics;

import net.atlanticbb.tantlinger.ui.text.actions.SpecmanFontSizeAction;
import specman.Specman;

import javax.swing.text.MutableAttributeSet;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import java.awt.*;
import java.util.List;
import java.io.IOException;
import java.io.InputStream;

public class Styles {
    public static final int FONTSIZE = SpecmanFontSizeAction.DEFAULT_FONTSIZE;
    public static final int SCHRITTNR_FONTSIZE = 10;

    public static MutableAttributeSet ganzerSchrittGeloeschtStil = new SimpleAttributeSet();
    public static MutableAttributeSet standardTextBackground = new SimpleAttributeSet();

    private static final String MONOSPACE_FONTFILE = "fonts/courierprime/CourierPrime.ttf";

    public static final List<String> FONTFILES = List.of(
      "fonts/sitka/SitkaDisplay.ttf",
      "fonts/sitka/SitkaDisplay-Italic.ttf",
      "fonts/sitka/SitkaDisplay-Bold.ttf",
      "fonts/sitka/SitkaDisplay-BoldItalic.ttf",

      "fonts/roboto/Roboto-Regular.ttf",
      "fonts/roboto/Roboto-Italic.ttf",
      "fonts/roboto/Roboto-Bold.ttf",
      "fonts/roboto/Roboto-BoldItalic.ttf",

      MONOSPACE_FONTFILE,
      "fonts/courierprime/CourierPrime-Italic.ttf",
      "fonts/courierprime/CourierPrime-Bold.ttf",
      "fonts/courierprime/CourierPrime-BoldItalic.ttf",

      "fonts/comicneue/ComicNeue.ttf",
      "fonts/comicneue/ComicNeue-Italic.ttf",
      "fonts/comicneue/ComicNeue-Bold.ttf",
      "fonts/comicneue/ComicNeue-BoldItalic.ttf"
    );

    public static Font DEFAULTFONT;

    /** Specman's shipped monospace font. Its AWT family name ("Courier Prime") differs from the name
     * used in HTML and PDF ("CourierPrime"), so take it from the registered font instead of spelling it out. */
    public static Font MONOSPACEFONT;

    static {
        try {
          for (String fontFile : FONTFILES) {
            Font registeredFont = registerFont(fontFile);
            if (DEFAULTFONT == null) {
              DEFAULTFONT = registeredFont;
            }
            if (fontFile.equals(MONOSPACE_FONTFILE)) {
              MONOSPACEFONT = registeredFont;
            }
          }
        }
        catch(Exception x) {
            x.printStackTrace();
        }
    }

    private static Font registerFont(String ttfFilename) throws FontFormatException, IOException {
      try (InputStream fontsStream = Specman.class.getClassLoader().getResourceAsStream(ttfFilename)) {
        Font font = Font.createFont(Font.TRUETYPE_FONT, fontsStream);
        GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont( font );
        return font;
      }
    }

    // Shipped with Specman and embedded into the PDF, so the labels look the same there.
    public static Font labelFont = new Font("Roboto", Font.BOLD, SCHRITTNR_FONTSIZE);

    public static Font metaTagFont = new Font("Roboto", Font.PLAIN, SCHRITTNR_FONTSIZE);

    public static final Color Schriftfarbe_Geloescht = Color.LIGHT_GRAY;
    public static final Color Hintergrundfarbe_Deviderbar = Color.LIGHT_GRAY;
    public static final Color DIAGRAMM_LINE_COLOR = Color.black;
    public static final Color PROBLEM_COLOR = new Color(160, 0, 0);
    public static final Color TEXT_BACKGROUND_COLOR_STANDARD = new Color(255, 255, 255, 0);
    public static final Color BACKGROUND_COLOR_STANDARD = Color.white;
    public static final Color SCHRITTNUMMER_VORDERGRUNDFARBE = BACKGROUND_COLOR_STANDARD;
    public static final String INDIKATOR_GELOESCHT_MARKIERT = "line-through";
    public static final ReadWriteColor SCHRITTNUMMER_FARBE = new ReadWriteColor(Color.LIGHT_GRAY);
    public static final ReadWriteColor DELETED_BACKGROUND_COLOR = new ReadWriteColor(Color.BLACK);
    static {
        StyleConstants.setBackground(ganzerSchrittGeloeschtStil, DELETED_BACKGROUND_COLOR.color);
        StyleConstants.setStrikeThrough(ganzerSchrittGeloeschtStil, true);
        StyleConstants.setForeground(ganzerSchrittGeloeschtStil, Schriftfarbe_Geloescht);

        StyleConstants.setBackground(standardTextBackground, TEXT_BACKGROUND_COLOR_STANDARD);
    }

}
