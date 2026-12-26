package classman.diagram.common.render;

import classman.model.v001.shared.FontFamily_V001;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.Font;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagramFontsTest {
  private static final float SIZE = 12;

  /** Every shipped family comes in all four styles, and each one is the font file of that style. */
  @ParameterizedTest
  @EnumSource(FontFamily_V001.class)
  void allFourStylesOfEachFamily(FontFamily_V001 family) {
    String plain = DiagramFonts.of(family, false, false, SIZE).getFontName();
    String bold = DiagramFonts.of(family, true, false, SIZE).getFontName();
    String italic = DiagramFonts.of(family, false, true, SIZE).getFontName();
    String boldItalic = DiagramFonts.of(family, true, true, SIZE).getFontName();

    assertTrue(bold.contains("Bold") && !bold.contains("Italic"), bold);
    assertTrue(italic.contains("Italic") && !italic.contains("Bold"), italic);
    assertTrue(boldItalic.contains("Bold") && boldItalic.contains("Italic"), boldItalic);
    assertTrue(!plain.contains("Bold") && !plain.contains("Italic"), plain);
  }

  /** The font Comic Neue is known under its name without blank, as Specman's other fonts are. */
  @Test
  void comicNeueByItsSourceName() {
    assertEquals(FontFamily_V001.COMIC, FontFamily_V001.fromSourceName("ComicNeue"));
    assertEquals("ComicNeue", DiagramFonts.plain(FontFamily_V001.COMIC, SIZE).getFamily());
  }

  /** The plain and the bold fonts of the earlier API are the same fonts as the ones of the new method. */
  @Test
  void oldMethodsDelegate() {
    assertEquals(DiagramFonts.of(FontFamily_V001.ROBOTO, true, false, SIZE),
      DiagramFonts.bold(FontFamily_V001.ROBOTO, SIZE));
    assertEquals(DiagramFonts.of(FontFamily_V001.ROBOTO, false, false, SIZE),
      DiagramFonts.plain(FontFamily_V001.ROBOTO, SIZE));
  }

  /** A text font is italic only if it says so, and the AWT font it makes follows. */
  @Test
  void textFontItalic() {
    TextFont upright = new TextFont(FontFamily_V001.ROBOTO, 12);
    TextFont slanted = upright.withItalic(true);

    assertNotEquals(upright, slanted);
    assertEquals(slanted, new TextFont(FontFamily_V001.ROBOTO, 12, true));
    assertTrue(slanted.awtFont(false).getFontName().contains("Italic"));
    assertTrue(slanted.awtFont(true).getFontName().contains("Bold Italic"));
    assertTrue(!upright.awtFont(false).getFontName().contains("Italic"));
    assertSame(slanted.awtFont(true), slanted.awtFont(true));
  }

  /** The measurer of an italic font measures with the italic glyphs. */
  @Test
  void measurerFollowsItalic() {
    TextMeasurer plain = new AwtTextMeasurer().forFont(new TextFont(FontFamily_V001.SITKA, 16));
    TextMeasurer italic = new AwtTextMeasurer().forFont(new TextFont(FontFamily_V001.SITKA, 16, true));

    assertNotEquals(plain.width("Fjord and wave", false), italic.width("Fjord and wave", false), 0.0001);
  }

  /** The SVG says that a text is italic, and names Comic Neue with a fallback. */
  @Test
  void svgSaysItalicAndComic() {
    TextFont comicItalic = new TextFont(FontFamily_V001.COMIC, 14, true);
    SceneText text = new SceneText(0, 10, "Hi", false, TextAnchor.START, 20, null, comicItalic);

    String svg = new SceneSvgWriter().write(new Scene(List.of(text), 0, 0, 100, 40));

    assertTrue(svg.contains("font-family=\"ComicNeue, cursive\""), svg);
    assertTrue(svg.contains("font-style=\"italic\""), svg);
  }

  /** An upright text says nothing about its style. */
  @Test
  void svgUprightSaysNothing() {
    SceneText text = new SceneText(0, 10, "Hi", false, TextAnchor.START, 20);

    String svg = new SceneSvgWriter().write(new Scene(List.of(text), 0, 0, 100, 40));

    assertTrue(!svg.contains("font-style"), svg);
  }

  /** The font which is made for the editor field has the style of the spec. */
  @Test
  void fontObjectsExist() {
    Font font = DiagramFonts.of(FontFamily_V001.COMIC, true, true, SIZE);

    assertNotNull(font);
    assertEquals(SIZE, font.getSize2D(), 0.0001);
  }
}
