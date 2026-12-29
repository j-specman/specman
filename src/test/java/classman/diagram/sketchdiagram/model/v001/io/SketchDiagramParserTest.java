package classman.diagram.sketchdiagram.model.v001.io;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.FontFamily_V001;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.sketchdiagram.model.v001.BoxModel_V001;
import classman.diagram.sketchdiagram.model.v001.EllipseModel_V001;
import classman.diagram.sketchdiagram.model.v001.IconModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.HorizontalAlign_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.LinePattern_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.TextFieldModel_V001;
import classman.diagram.sketchdiagram.model.v001.VerticalAlign_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SketchDiagramParserTest {

  private final SketchDiagramParser_V001 parser = new SketchDiagramParser_V001();

  private SketchDiagramModel_V001 parse(String body) throws SketchDiagramParseException {
    return parser.parse("sketchdiagram { " + body + " }");
  }

  private String problemOf(String body) {
    return assertThrows(SketchDiagramParseException.class, () -> parse(body)).getMessage();
  }

  /** The name, the ID and the grid of the diagram. */
  @Test
  void diagramFields() throws Exception {
    SketchDiagramModel_V001 diagram = parser.parse("sketchdiagram \"Mouse gesture\" was(yellow, Old) (04de91aa) { settings { grid=10 } }");

    assertEquals("Mouse gesture", diagram.name);
    assertEquals("yellow", diagram.nameChange.changeSet);
    assertEquals("Old", diagram.nameChange.backup);
    assertEquals("04de91aa", diagram.id);
    assertEquals(10, diagram.settings.grid);
  }

  /** The grid and the zoom of the editor are settings of the diagram. */
  @Test
  void zoomOfTheDiagram() throws Exception {
    SketchDiagramModel_V001 diagram = parser.parse("sketchdiagram { settings { grid=5 zoom=150 } }");
    SketchDiagramModel_V001 zoomOnly = parser.parse("sketchdiagram { settings { zoom=80 } }");

    assertEquals(150, diagram.settings.zoom);
    assertEquals(5, diagram.settings.grid);
    assertEquals(80, zoomOnly.settings.zoom);
    assertNull(parse("").settings.zoom);
    assertThrows(SketchDiagramParseException.class, () -> parser.parse("sketchdiagram { settings { zoom=0 } }"));
  }

  /** The hand-drawn look is a word of the outline, which may stand once. */
  @Test
  void sketchyOutline() throws Exception {
    assertTrue(((BoxModel_V001) parse("box at(0, 0) width=10 line(dotted, sketchy)").elements.get(0))
        .outline.isSketchy);
    assertTrue(problemOf("box at(0, 0) width=10 line(sketchy, sketchy)").contains("sketchy twice"));
  }

  /** A setting stands once, a zoom is a number which fits, and only known settings are allowed. */
  @Test
  void settingsAreChecked() {
    assertTrue(problemOf("settings { grid=5 grid=6 }").contains("grid\" twice"));
    assertTrue(problemOf("settings { zoom=1 zoom=2 }").contains("zoom\" twice"));
    assertTrue(problemOf("settings { zoom=99999999999 }").contains("too large"));
    assertTrue(problemOf("settings { zoom=0 }").contains("at least 1"));
    assertThrows(SketchDiagramParseException.class, () -> parse("settings { color=1 }"));
  }

  /** A diagram without name, ID and grid has none of them. */
  @Test
  void diagramWithoutAnything() throws Exception {
    SketchDiagramModel_V001 diagram = parse("");

    assertNull(diagram.name);
    assertNull(diagram.id);
    assertNull(diagram.settings.grid);
    assertTrue(diagram.elements.isEmpty());
  }

  /** All parts of a box. */
  @Test
  void boxFields() throws Exception {
    BoxModel_V001 box = (BoxModel_V001) parse("box (b1b1b1b1) change(added, yellow) at(40, -30) size(120, 60) radius=12"
      + " align(right, bottom) bold italic style(fill=\"#fff2b3\", font=ComicNeue) line(width=2, dashed)"
      + " \"Save\\nnow\" was(yellow, \"Store\")").elements.get(0);

    assertEquals("b1b1b1b1", box.id);
    assertEquals(ChangeType_V001.ADDED, box.change.type);
    assertEquals(40, box.x);
    assertEquals(-30, box.y);
    assertEquals(120, box.width);
    assertEquals(60, box.height);
    assertEquals(12, box.radius);
    assertEquals(HorizontalAlign_V001.RIGHT, box.align.horizontal);
    assertEquals(VerticalAlign_V001.BOTTOM, box.align.vertical);
    assertTrue(box.bold);
    assertTrue(box.italic);
    assertEquals("#fff2b3", box.style.fill);
    assertEquals(FontFamily_V001.COMIC, box.style.font);
    assertEquals(2, box.outline.width);
    assertEquals(LinePattern_V001.DASHED, box.outline.pattern);
    assertEquals("Save\nnow", box.text);
    assertEquals("Store", box.textChange.backup);
  }

  /** A box with the bare minimum has the standard look everywhere. */
  @Test
  void boxDefaults() throws Exception {
    BoxModel_V001 box = (BoxModel_V001) parse("box at(1, 2) width=30").elements.get(0);

    assertNull(box.id);
    assertNull(box.change);
    assertEquals(30, box.width);
    assertNull(box.height);
    assertEquals(0, box.radius);
    assertNull(box.align);
    assertFalse(box.bold);
    assertFalse(box.italic);
    assertTrue(box.style.isStandard());
    assertTrue(box.outline.isStandard());
    assertNull(box.text);
  }

  /** An ellipse and a text field have the parts of a box without the radius, a text field without the outline. */
  @Test
  void ellipseAndTextField() throws Exception {
    List<AbstractElementModel_V001> elements =
      parse("ellipse at(1, 2) size(30, 40) line(dotted) \"OK\" text at(5, 6) width=70 style(fill=\"#ffffff\") \"Hint\"")
        .elements;

    EllipseModel_V001 ellipse = (EllipseModel_V001) elements.get(0);
    TextFieldModel_V001 textField = (TextFieldModel_V001) elements.get(1);
    assertEquals(LinePattern_V001.DOTTED, ellipse.outline.pattern);
    assertEquals("OK", ellipse.text);
    assertEquals(70, textField.width);
    assertEquals("#ffffff", textField.style.fill);
    assertEquals("Hint", textField.text);
  }

  /** An icon is opaque unless it says how many percent of its colors it keeps. */
  @Test
  void iconOpacity() throws Exception {
    List<AbstractElementModel_V001> elements = parse("icon at(0, 0) size(16, 16) \"a\" icon at(0, 0) size(16, 16) opacity=40 \"b\"").elements;

    assertEquals(100, ((IconModel_V001) elements.get(0)).opacity);
    assertEquals(40, ((IconModel_V001) elements.get(1)).opacity);
    assertTrue(problemOf("icon at(0, 0) size(16, 16) opacity=0 \"a\"").contains("opacity"));
    assertTrue(problemOf("icon at(0, 0) size(16, 16) opacity=101 \"a\"").contains("opacity"));
  }

  /** The ID of the stereotype stands behind the name of an icon, and is optional. */
  @Test
  void iconStereotypeId() throws Exception {
    List<AbstractElementModel_V001> elements = parse("icon at(0, 0) size(16, 16) \"a\" icon at(0, 0) size(16, 16) \"b\" (7b2f90c1)").elements;

    assertNull(((IconModel_V001) elements.get(0)).stereotypeId);
    assertEquals("7b2f90c1", ((IconModel_V001) elements.get(1)).stereotypeId);
  }

  /** The ends of a line: free points, a shape glued at its middle and one glued at a percent of its circumference. */
  @Test
  void lineEnds() throws Exception {
    LineModel_V001 free = (LineModel_V001) parse("line from (1, 2) via (3, 4) (5, 6) to (7, 8)").elements.get(0);
    LineModel_V001 glued = (LineModel_V001) parse("line from b1b1b1b1 to e1e1e1e1@25%").elements.get(0);

    assertEquals(1, free.start.x);
    assertEquals(2, free.start.y);
    assertEquals(2, free.waypoints.size());
    assertEquals(5, free.waypoints.get(1).x);
    assertEquals(8, free.end.y);
    assertEquals("b1b1b1b1", glued.start.shapeId);
    assertNull(glued.start.percent);
    assertEquals("e1e1e1e1", glued.end.shapeId);
    assertEquals(25, glued.end.percent);
  }

  /** The arrows and the look of a line. */
  @Test
  void lineLook() throws Exception {
    LineModel_V001 line = (LineModel_V001) parse("line (a0a0a0a1) from (0, 0) to (9, 9) arrows(start, end)"
      + " style(linecolor=\"#cc0000\") line(width=3)").elements.get(0);

    assertEquals(Arrowhead_V001.OPEN, line.startArrowhead);
    assertEquals(Arrowhead_V001.OPEN, line.endArrowhead);
    assertEquals("#cc0000", line.style.lineColor);
    assertEquals(3, line.outline.width);
    assertEquals(LinePattern_V001.SOLID, line.outline.pattern);
  }

  /** The kind of an arrowhead is named after the end, an end alone is an open arrowhead. */
  @Test
  void arrowheadKinds() throws Exception {
    LineModel_V001 line = (LineModel_V001) parse("line from (0, 0) to (9, 9) arrows(start=hollow, end=filled)").elements.get(0);
    LineModel_V001 open = (LineModel_V001) parse("line from (0, 0) to (9, 9) arrows(end=open)").elements.get(0);

    assertEquals(Arrowhead_V001.HOLLOW, line.startArrowhead);
    assertEquals(Arrowhead_V001.FILLED, line.endArrowhead);
    assertEquals(Arrowhead_V001.NONE, open.startArrowhead);
    assertEquals(Arrowhead_V001.OPEN, open.endArrowhead);
    assertThrows(SketchDiagramParseException.class, () -> parse("line from (0, 0) to (9, 9) arrows(end, end=filled)"));
  }

  /** The size of an arrowhead follows its kind, medium is the standard. */
  @Test
  void arrowheadSizes() throws Exception {
    LineModel_V001 both = (LineModel_V001) parse(
      "line from (0, 0) to (9, 9) arrows(start=hollow large, end=filled small)").elements.get(0);
    LineModel_V001 openSmall = (LineModel_V001) parse("line from (0, 0) to (9, 9) arrows(end small)").elements.get(0);
    LineModel_V001 plain = (LineModel_V001) parse("line from (0, 0) to (9, 9) arrows(start, end=filled medium)").elements.get(0);

    assertEquals(ArrowSize_V001.LARGE, both.startArrowSize);
    assertEquals(ArrowSize_V001.SMALL, both.endArrowSize);
    assertEquals(Arrowhead_V001.OPEN, openSmall.endArrowhead);
    assertEquals(ArrowSize_V001.SMALL, openSmall.endArrowSize);
    assertEquals(ArrowSize_V001.MEDIUM, openSmall.startArrowSize);
    assertEquals(ArrowSize_V001.MEDIUM, plain.startArrowSize);
    assertEquals(ArrowSize_V001.MEDIUM, plain.endArrowSize);
    assertThrows(SketchDiagramParseException.class, () -> parse("line from (0, 0) to (9, 9) arrows(end small large)"));
  }

  /** A line is closed if start and end are the same free point and it has at least two waypoints. */
  @Test
  void closedLine() throws Exception {
    List<AbstractElementModel_V001> elements = parse("line from (0, 0) via (9, 0) (9, 9) to (0, 0)"
      + " line from (0, 0) via (9, 0) to (0, 0) line from (0, 0) via (9, 0) (9, 9) to (1, 0)"
      + " line from b1b1b1b1 via (9, 0) (9, 9) to b1b1b1b1").elements;

    assertTrue(((LineModel_V001) elements.get(0)).isClosed());
    assertFalse(((LineModel_V001) elements.get(1)).isClosed());
    assertFalse(((LineModel_V001) elements.get(2)).isClosed());
    assertFalse(((LineModel_V001) elements.get(3)).isClosed());
  }

  /** Groups hold their members in order and can be nested, allElements lists a group before its members. */
  @Test
  void nestedGroups() throws Exception {
    SketchDiagramModel_V001 diagram = parse("box (b0000001) at(0, 0) width=1 group (9f9f9f9f) change(added, yellow) {"
      + " box (b0000002) at(0, 0) width=1 group (9f9f9f9e) { text (d0000001) at(0, 0) width=1 } }"
      + " box (b0000003) at(0, 0) width=1");

    assertEquals(3, diagram.elements.size());
    GroupModel_V001 outer = (GroupModel_V001) diagram.elements.get(1);
    assertEquals(ChangeType_V001.ADDED, outer.change.type);
    assertEquals(2, outer.members.size());
    List<String> ids = diagram.allElements().stream().map(element -> element.id).toList();
    assertEquals(List.of("b0000001", "9f9f9f9f", "b0000002", "9f9f9f9e", "d0000001", "b0000003"), ids);
  }

  /** Numbers which can't be right are reported with their place. */
  @Test
  void numbersOutOfRange() {
    assertTrue(problemOf("box at(0, 0) width=0").contains("The width must be at least 1"));
    assertTrue(problemOf("box at(0, 0) size(5, 0)").contains("The height must be at least 1"));
    assertTrue(problemOf("box at(0, 0) width=5 radius=-1").contains("The radius must be at least 0"));
    assertTrue(problemOf("box at(0, 0) width=5 line(width=0)").contains("must be at least 1"));
    assertTrue(problemOf("line from b1b1b1b1@101% to (0, 0)").contains("from 0 to 100"));
    assertTrue(problemOf("box at(99999999999, 0) width=5").contains("too large"));
    assertThrows(SketchDiagramParseException.class, () -> parser.parse("sketchdiagram { settings { grid=0 } }"));
  }

  /** A line has each of its parts once. */
  @Test
  void doubleParts() {
    assertTrue(problemOf("box at(0, 0) width=5 line(dashed, dotted)").contains("not both"));
    assertTrue(problemOf("box at(0, 0) width=5 line(dashed, dashed)").contains("not both"));
    assertTrue(problemOf("box at(0, 0) width=5 line(width=1, width=2)").contains("width twice"));
    assertTrue(problemOf("line from (0, 0) to (1, 1) arrows(end, end)").contains("end twice"));
  }

  /** A text field has no line color, a line no font. */
  @Test
  void styleOfTheKind() {
    assertTrue(problemOf("text at(0, 0) width=5 style(linecolor=\"#000000\")").contains("A text field has no linecolor"));
    assertTrue(problemOf("line from (0, 0) to (1, 1) style(font=Roboto)").contains("A line has no font"));
  }

  /** Unknown change types are named. */
  @Test
  void unknownChangeType() {
    assertTrue(problemOf("box change(moved, yellow) at(0, 0) width=5").contains("Unknown change type moved"));
  }
}
