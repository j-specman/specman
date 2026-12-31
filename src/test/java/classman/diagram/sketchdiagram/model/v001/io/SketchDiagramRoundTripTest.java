package classman.diagram.sketchdiagram.model.v001.io;

import classman.VersionInHeader;
import classman.diagram.common.model.v001.io.ClassDiagramDump;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SketchDiagramRoundTripTest {
  /** A diagram in the canonical form with every part there is. */
  private static final String EXAMPLE = "// {\"classmanVersion\":\"0.1\",\"modelType\":\"SketchDiagramModel_V001\"}\n"
    + "sketchdiagram Gesture was(yellow, \"Old name\") (a1b2c3d4) {\n"
    + "    settings {\n"
    + "        grid=10\n"
    + "        zoom=150\n"
    + "    }\n"
    + "    box (b1b1b1b1) change(added, yellow) at(40, 30) size(120, 60) radius=12 align(center, middle) bold italic"
    + " style(fill=\"#fff2b3\", textcolor=\"#222222\", linecolor=\"#cc0000\", font=ComicNeue, fontsize=14)"
    + " line(width=2, dashed, sketchy) \"Save\\nnow\" was(yellow, Store)\n"
    + "    box at(0, 0) width=10\n"
    + "    ellipse (e1e1e1e1) at(200, -30) size(80, 60) line(dotted) \"OK\"\n"
    + "    text (d1d1d1d1) change(removed, blue) at(40, 120) width=160 italic \"Hint\" was(blue, \"\")\n"
    + "    text at(40, 160) size(160, 60) align(left, bottom) style(fill=\"#ffffff80\")\n"
    + "    line (a0a0a0a1) from b1b1b1b1@25% via (180, 60) (200, 70) to e1e1e1e1 arrows(start, end)"
    + " style(linecolor=\"#003399\") line(width=3, dotted)\n"
    + "    line from d1d1d1d1 to (5, 5) arrows(end)\n"
    + "    icon (1c0c0c01) change(added, yellow) at(5, 6) size(24, 24) \"calendar\"\n"
    + "    icon (1c0c0c02) at(40, 6) size(24, 24) opacity=40 \"trash\" (7b2f90c1)\n"
    + "    line from (60, 60) to (90, 60) arrows(start=hollow large, end small)\n"
    + "    line from (60, 70) to (90, 70) arrows(start=filled small, end=filled large)\n"
    + "    line from (10, 200) via (50, 200) (30, 240) to (10, 200) style(fill=\"#ffe0e0\")\n"
    + "    group (9f9f9f9f) change(added, yellow) {\n"
    + "        box at(0, 300) size(30, 30)\n"
    + "        group {\n"
    + "            text at(1, 2) width=3 \"x\"\n"
    + "        }\n"
    + "    }\n"
    + "}\n";

  private final SketchDiagramParser_V001 parser = new SketchDiagramParser_V001();
  private final SketchDiagramSerializer_V001 serializer = new SketchDiagramSerializer_V001();

  /** The example is already in the canonical form, so writing it gives the same text. */
  @Test
  void exampleUnchanged() throws Exception {
    assertEquals(EXAMPLE, VersionInHeader.pinned(serializer.serialize(parser.parse(EXAMPLE))));
  }

  /** Writing a model and reading the text again gives the same model. */
  @Test
  void modelKept() throws Exception {
    SketchDiagramModel_V001 original = parser.parse(EXAMPLE);
    SketchDiagramModel_V001 again = parser.parse(serializer.serialize(original));
    assertEquals(ClassDiagramDump.of(original), ClassDiagramDump.of(again));
  }

  /** Whatever the order of blanks and line breaks is, the written text is the canonical form. */
  @Test
  void spacingNormalized() throws Exception {
    String untidy = "sketchdiagram{settings{grid=10} box at( 1 ,2 )size(3,4)\n\n  \"a\"\n line from(0,0)to(1,1)}";
    String written = serializer.serialize(parser.parse(untidy));

    assertTrue(written.contains("    box at(1, 2) size(3, 4) \"a\"\n    line from (0, 0) to (1, 1)\n"), written);
    assertEquals(written, serializer.serialize(parser.parse(written)));
  }

  /** A diagram which is named like a keyword gets quotes, and a name with blanks as well. */
  @Test
  void keywordNameQuoted() throws Exception {
    String keyword = serializer.serialize(parser.parse("sketchdiagram \"box\" { }"));
    String plain = serializer.serialize(parser.parse("sketchdiagram sketch-1 { }"));

    assertTrue(keyword.contains("sketchdiagram \"box\" {"), keyword);
    assertTrue(plain.contains("sketchdiagram sketch-1 {"), plain);
  }

  /** Quotes, backslashes and line breaks in a text survive. */
  @Test
  void textEscapes() throws Exception {
    String source = "sketchdiagram { text at(0, 0) width=9 \"a \\\"b\\\" \\\\ c\\nd\" }";
    SketchDiagramModel_V001 diagram = parser.parse(source);

    assertEquals("a \"b\" \\ c\nd", ((classman.diagram.sketchdiagram.model.v001.TextFieldModel_V001) diagram.elements.get(0)).text);
    assertEquals(ClassDiagramDump.of(diagram), ClassDiagramDump.of(parser.parse(serializer.serialize(diagram))));
  }
}
