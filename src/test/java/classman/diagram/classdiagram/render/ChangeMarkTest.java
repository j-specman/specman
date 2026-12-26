package classman.diagram.classdiagram.render;

import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static classman.diagram.classdiagram.render.SceneTestHelper.all;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How added, removed and changed elements and texts are drawn. Yellow is the only change set the test knows. */
class ChangeMarkTest {
  private static final String YELLOW = "#ffff00";
  private static final String PALE_YELLOW = "#ffff99";
  private static final double HALF_FRAME = DiagramStyle.FRAME_STROKE_WIDTH / 2;

  private final ClassDiagramLayouter layouter = new ClassDiagramLayouter(new FixedTextMeasurer(),
      changeSet -> "yellow".equals(changeSet) ? YELLOW : null);

  private Scene layout(String elements) throws ClassDiagramParseException {
    return layouter.layout(new ClassDiagramParser_V001().parse("classdiagram {\n" + elements + "\n}"));
  }

  private static List<SceneRectangle> rectanglesFilled(Scene scene, String fill) {
    return all(scene, SceneRectangle.class).stream().filter(rectangle -> fill.equals(rectangle.fill)).toList();
  }

  /** An added class has a frame in the strong color below its box, and the scene has room for the frame. */
  @Test
  void addedClassFrame() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) change(added, yellow) at(0, 0)");
    List<SceneRectangle> rectangles = all(scene, SceneRectangle.class);
    assertEquals(YELLOW, rectangles.get(0).stroke);
    assertEquals(DiagramStyle.FRAME_STROKE_WIDTH, rectangles.get(0).strokeWidth);
    assertEquals(null, rectangles.get(0).fill);
    assertEquals(ClassDiagramStyle.CLASS_FILL, rectangles.get(1).fill);
    assertEquals(-HALF_FRAME, scene.x);
    assertEquals(-HALF_FRAME, scene.y);
    assertEquals(rectangles.get(1).width + 2 * HALF_FRAME, scene.width);
  }

  /** A removed class is veiled, and a line goes through its name. */
  @Test
  void removedClassVeiled() throws ClassDiagramParseException {
    Scene scene = layout("class Aa (aaaaaaaa) change(removed, yellow) at(0, 0)");
    assertNotEquals(ClassDiagramStyle.CLASS_FILL, all(scene, SceneRectangle.class).get(1).fill);
    SceneText name = SceneTestHelper.textNamed(scene, "Aa");
    assertEquals(DiagramStyle.VEILED_MARKED_TEXT, name.fill);
    SceneLine strike = strikes(scene).get(0);
    assertEquals(name.left() - 1, strike.x1);
    assertEquals(name.left() + name.width + 1, strike.x2);
  }

  /** The name of a removed class has the strong color of the change set behind it, like a removed text in Specman. */
  @Test
  void removedClassNameHighlighted() throws ClassDiagramParseException {
    Scene scene = layout("class Aa (aaaaaaaa) change(removed, yellow) at(0, 0)");
    SceneText name = SceneTestHelper.textNamed(scene, "Aa");
    List<SceneRectangle> highlights = rectanglesFilled(scene, YELLOW);
    assertEquals(1, highlights.size());
    assertTrue(highlights.get(0).x <= name.left() && highlights.get(0).x + highlights.get(0).width >= name.left() + name.width);
  }

  /** The text of a removed note has the strong color behind it. */
  @Test
  void removedNoteTextHighlighted() throws ClassDiagramParseException {
    Scene scene = layout("note change(removed, yellow) at(0, 0) \"gone\"");
    assertEquals(1, rectanglesFilled(scene, YELLOW).size());
  }

  private static List<SceneLine> strikes(Scene scene) {
    return all(scene, SceneLine.class).stream().filter(line -> DiagramStyle.STRIKE_COLOR.equals(line.stroke)).toList();
  }

  /** A change set which the host doesn't know gets the color for unknown change sets. */
  @Test
  void unknownChangeSetColor() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) change(added, nobody) at(0, 0)");
    assertEquals(DiagramStyle.UNKNOWN_CHANGE_COLOR, all(scene, SceneRectangle.class).get(0).stroke);
  }

  /** A removed attribute has a pale row, the strong color behind its text and a line through it. */
  @Test
  void removedAttributeRow() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) { x change(removed, yellow) }");
    SceneRectangle box = all(scene, SceneRectangle.class).get(0);
    SceneRectangle row = rectanglesFilled(scene, PALE_YELLOW).get(0);
    assertEquals(box.width - 2, row.width);
    SceneText text = SceneTestHelper.textNamed(scene, "x");
    SceneRectangle highlight = rectanglesFilled(scene, YELLOW).get(0);
    assertEquals(text.left() - DiagramStyle.HIGHLIGHT_MARGIN, highlight.x);
    assertEquals(text.width + 2 * DiagramStyle.HIGHLIGHT_MARGIN, highlight.width);
    assertEquals(1, strikes(scene).size());
  }

  /** An added attribute is not struck through. */
  @Test
  void addedAttributeWithoutStrike() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) { x change(added, yellow) }");
    assertEquals(1, rectanglesFilled(scene, YELLOW).size());
    assertTrue(strikes(scene).isEmpty());
  }

  /** The background of a changed text is exactly as wide as that text, not as the whole attribute line. */
  @Test
  void changedTextHighlight() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) { -name was(yellow, nick) }");
    SceneText line = SceneTestHelper.textNamed(scene, "-name");
    SceneRectangle highlight = rectanglesFilled(scene, YELLOW).get(0);
    assertEquals(line.left() + 10 - DiagramStyle.HIGHLIGHT_MARGIN, highlight.x);
    assertEquals(40 + 2 * DiagramStyle.HIGHLIGHT_MARGIN, highlight.width);
    assertTrue(highlight.keepsVisible, "the highlight of a change must stay noticeable when the diagram is small");
    assertEquals(1, rectanglesFilled(scene, YELLOW).size());
  }

  /** The visibility sign of an attribute has its own mark, which is highlighted like the name. */
  @Test
  void changedVisibilityHighlight() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) {\n  + was(yellow, \"-\") x\n}");
    SceneText line = SceneTestHelper.textNamed(scene, "+x");
    SceneRectangle highlight = rectanglesFilled(scene, YELLOW).get(0);
    assertEquals(line.left() - DiagramStyle.HIGHLIGHT_MARGIN, highlight.x);
    assertEquals(10 + 2 * DiagramStyle.HIGHLIGHT_MARGIN, highlight.width);
    assertEquals(1, rectanglesFilled(scene, YELLOW).size());
  }

  /** An info which a change set has removed keeps its text, has the strong color behind it and a line through it,
   * only through the info. */
  @Test
  void removedInfoStruck() throws ClassDiagramParseException {
    double margin = DiagramStyle.HIGHLIGHT_MARGIN;
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) {\n  x [a, b change(removed, yellow), c]\n}");
    SceneText line = SceneTestHelper.textNamed(scene, "x [a, b, c]");
    List<SceneRectangle> highlights = rectanglesFilled(scene, YELLOW);
    assertEquals(1, highlights.size());
    assertEquals(line.left() + 60 - margin, highlights.get(0).x);
    assertEquals(10 + 2 * margin, highlights.get(0).width);
    List<SceneLine> strikes = strikes(scene);
    assertEquals(1, strikes.size());
    assertEquals(line.left() + 60 - 1, strikes.get(0).x1);
    assertEquals(line.left() + 70 + 1, strikes.get(0).x2);
  }

  /** A stereotype which a change set has removed keeps its text, has the strong color behind it and a line through
   * it. An added one has the color and no line. */
  @Test
  void removedAndAddedStereotype() throws ClassDiagramParseException {
    Scene removed = layout("class A (aaaaaaaa) at(0, 0) <<Entity>> change(removed, yellow)");
    assertEquals(1, rectanglesFilled(removed, YELLOW).size());
    assertEquals(1, strikes(removed).size());
    assertEquals(strikes(removed).get(0).x2 - strikes(removed).get(0).x1 - 2,
      SceneTestHelper.textNamed(removed, "<<Entity>>").width);

    Scene added = layout("class A (aaaaaaaa) at(0, 0) <<Entity>> change(added, yellow)");
    assertEquals(1, rectanglesFilled(added, YELLOW).size());
    assertTrue(strikes(added).isEmpty());
  }

  /** A stereotype whose text a change set has changed is marked as a whole. */
  @Test
  void changedStereotypeHighlighted() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) <<Entity>> was(yellow, Table)");
    assertEquals(1, rectanglesFilled(scene, YELLOW).size());
    assertTrue(strikes(scene).isEmpty());
  }

  /** A tagged value which a change set has added has the strong color behind its row only, a removed one keeps its
   * text and has a line through it as well. The other tagged values stay as they are. */
  @Test
  void addedAndRemovedTaggedValue() throws ClassDiagramParseException {
    Scene added = layout("class A (aaaaaaaa) at(0, 0) {a=1 change(added, yellow), b=2}");
    assertEquals(1, rectanglesFilled(added, YELLOW).size());
    assertEquals(SceneTestHelper.textNamed(added, "{a=1}").y - 15 + 1, rectanglesFilled(added, YELLOW).get(0).y);
    assertTrue(strikes(added).isEmpty());

    Scene removed = layout("class A (aaaaaaaa) at(0, 0) {a=1 change(removed, yellow), b=2}");
    assertEquals(1, rectanglesFilled(removed, YELLOW).size());
    assertEquals(1, strikes(removed).size());
    assertTrue(SceneTestHelper.texts(removed).contains("{a=1}"));
  }

  /** The key and the value of a tagged value are marked on their own, when a change set has changed them. */
  @Test
  void changedTaggedValueParts() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) {a=1 was(yellow, 0), b=2}");
    SceneText row = SceneTestHelper.textNamed(scene, "{a=1}");
    List<SceneRectangle> highlights = rectanglesFilled(scene, YELLOW);
    assertEquals(1, highlights.size());
    assertEquals(row.left() + 30 - DiagramStyle.HIGHLIGHT_MARGIN, highlights.get(0).x);
    assertEquals(10 + 2 * DiagramStyle.HIGHLIGHT_MARGIN, highlights.get(0).width);
  }

  /** An info which a change set has added has the strong color behind it, and no line through it. */
  @Test
  void addedInfoHighlighted() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) {\n  x [a, b change(added, yellow)]\n}");
    SceneText line = SceneTestHelper.textNamed(scene, "x [a, b]");
    List<SceneRectangle> highlights = rectanglesFilled(scene, YELLOW);
    assertEquals(1, highlights.size());
    assertEquals(line.left() + 60 - DiagramStyle.HIGHLIGHT_MARGIN, highlights.get(0).x);
    assertTrue(strikes(scene).isEmpty());
  }

  /** A source which marks a removed info as the empty text with a mark of its old text (as the format allows): the
   * info is not shown, and the characters next to the gap are marked: on both sides in the middle, at the start only
   * the one after the gap, at the end only the one before it. */
  @Test
  void removedInfoMarksNeighbors() throws ClassDiagramParseException {
    double margin = DiagramStyle.HIGHLIGHT_MARGIN;
    Scene middle = layout("class A (aaaaaaaa) at(0, 0) {\n  x [a, \"\" was(yellow, b), c]\n}");
    SceneText line = SceneTestHelper.textNamed(middle, "x [a, c]");
    assertEquals(List.of(line.left() + 30 - margin, line.left() + 60 - margin),
      rectanglesFilled(middle, YELLOW).stream().map(highlight -> highlight.x).toList());

    Scene start = layout("class A (aaaaaaaa) at(0, 0) {\n  x [\"\" was(yellow, b), a, c]\n}");
    assertEquals(List.of(line.left() + 30 - margin), rectanglesFilled(start, YELLOW).stream().map(h -> h.x).toList());

    Scene end = layout("class A (aaaaaaaa) at(0, 0) {\n  x [a, c, \"\" was(yellow, b)]\n}");
    assertEquals(List.of(line.left() + 60 - margin), rectanglesFilled(end, YELLOW).stream().map(h -> h.x).toList());
  }

  /** If all infos are removed the brackets go, and the last character before them is marked. */
  @Test
  void allInfosRemoved() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) {\n  x [\"\" was(yellow, b)]\n}");
    SceneText line = SceneTestHelper.textNamed(scene, "x");
    assertEquals(List.of(line.left() - DiagramStyle.HIGHLIGHT_MARGIN),
      rectanglesFilled(scene, YELLOW).stream().map(highlight -> highlight.x).toList());
  }

  /** A type which a change set has removed is not shown, and neither is its colon. The name is marked at its end. */
  @Test
  void removedTypeHasNoColon() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) {\n  name : \"\" was(yellow, String)\n}");
    SceneText line = SceneTestHelper.textNamed(scene, "name");
    assertEquals(List.of(line.left() + 30 - DiagramStyle.HIGHLIGHT_MARGIN),
      rectanglesFilled(scene, YELLOW).stream().map(highlight -> highlight.x).toList());
  }

  /** A text change in the class name marks all of the name, the box keeps its size. */
  @Test
  void changedNameKeepsBoxSize() throws ClassDiagramParseException {
    Scene marked = layout("class Hello was(yellow, \"A much longer old name\") (aaaaaaaa) at(0, 0)");
    Scene plain = layout("class Hello (aaaaaaaa) at(0, 0)");
    assertEquals(all(plain, SceneRectangle.class).get(0).width, all(marked, SceneRectangle.class).get(0).width);
    assertEquals(1, rectanglesFilled(marked, YELLOW).size());
  }

  /** Of a long changed note text only the new passage is highlighted, also where the note wraps its text. */
  @Test
  void changedNoteTextPartlyHighlighted() throws ClassDiagramParseException {
    Scene scene = layout("note at(0, 0) \"Please remember to call the customer today and say hello\" "
        + "was(yellow, \"remember to call the customer today and say hello\")");
    List<SceneRectangle> highlights = rectanglesFilled(scene, YELLOW);
    double highlightedWidth = 0;
    for (SceneRectangle highlight : highlights) {
      highlightedWidth += highlight.width - 2 * DiagramStyle.HIGHLIGHT_MARGIN;
    }
    assertEquals("Please ".length() * 10, highlightedWidth);
  }

  /** A changed note text of which little is left is highlighted as a whole. */
  @Test
  void mostlyChangedNoteTextWhollyHighlighted() throws ClassDiagramParseException {
    String backup = "Alpha beta gamma delta epsilon zeta eta theta iota kappa lambda";
    String current = "One two three four five six seven eight nine ten eleven twelve";
    Scene scene = layout("note at(0, 0) \"" + current + "\" was(yellow, \"" + backup + "\")");
    List<SceneText> lines = all(scene, SceneText.class);
    List<SceneRectangle> highlights = rectanglesFilled(scene, YELLOW);
    assertEquals(lines.size(), highlights.size());
    for (int i = 0; i < lines.size(); i++) {
      assertEquals(lines.get(i).width + 2 * DiagramStyle.HIGHLIGHT_MARGIN, highlights.get(i).width);
    }
  }

  /** The marks of what was added to an added class later are drawn like in any other class. */
  @Test
  void marksInAddedClassDrawn() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) change(added, yellow) at(0, 0) { x change(removed, yellow) }");
    assertFalse(rectanglesFilled(scene, YELLOW).isEmpty());
    assertFalse(strikes(scene).isEmpty());
  }

  /** The name of an added class was typed when the class was created, so a mark of the name is not drawn. */
  @Test
  void nameMarkOfAddedClassIgnored() throws ClassDiagramParseException {
    Scene scene = layout("class A was(yellow, B) (aaaaaaaa) change(added, yellow) at(0, 0)");
    assertTrue(rectanglesFilled(scene, YELLOW).isEmpty());
  }

  /** The marks inside a removed class are not drawn: the class is veiled and struck through as a whole. */
  @Test
  void marksInRemovedClassIgnored() throws ClassDiagramParseException {
    Scene plain = layout("class A (aaaaaaaa) change(removed, yellow) at(0, 0) { x }");
    Scene marked = layout("class A (aaaaaaaa) change(removed, yellow) at(0, 0) { x change(added, yellow) }");
    assertEquals(strikes(plain).size(), strikes(marked).size());
    assertEquals(rectanglesFilled(plain, YELLOW).size(), rectanglesFilled(marked, YELLOW).size());
  }

  /** An added relation has a thick line in the strong color below its own line, and its label is highlighted. */
  @Test
  void addedRelationHighlight() throws ClassDiagramParseException {
    Scene scene = layout("""
        class A (aaaaaaaa) at(0, 0)
        class B (bbbbbbbb) at(200, 0)
        association change(added, yellow) aaaaaaaa -- bbbbbbbb "x"
        """);
    List<ScenePolyline> lines = all(scene, ScenePolyline.class);
    assertEquals(YELLOW, lines.get(0).stroke);
    assertEquals(DiagramStyle.RELATION_HIGHLIGHT_WIDTH, lines.get(0).strokeWidth);
    assertEquals(DiagramStyle.STROKE, lines.get(1).stroke);
    assertEquals(1, rectanglesFilled(scene, YELLOW).size());
  }

  /** A removed relation is veiled, has a cross on its line and a struck through label on the strong color of the change set. */
  @Test
  void removedRelationCross() throws ClassDiagramParseException {
    Scene scene = layout("""
        class A (aaaaaaaa) at(0, 0)
        class B (bbbbbbbb) at(200, 0)
        association change(removed, yellow) aaaaaaaa -- bbbbbbbb "x"
        """);
    List<ScenePolyline> lines = all(scene, ScenePolyline.class);
    assertEquals(DiagramStyle.VEILED_LINE, lines.get(1).stroke);
    assertEquals(3, strikes(scene).size());
    assertEquals(1, rectanglesFilled(scene, YELLOW).size());
  }

  /** The triangle of an inheritance or implementation which a change set added or removed is filled with the strong
   * color, since it hides the thick line below it; an unmarked one stays white. */
  @Test
  void markedTriangleColored() throws ClassDiagramParseException {
    String classes = "class A (aaaaaaaa) at(0, 0)\nclass B (bbbbbbbb) at(200, 0)\n";
    assertEquals(YELLOW, all(layout(classes + "extends change(added, yellow) aaaaaaaa -> bbbbbbbb"),
        ScenePolygon.class).get(0).fill);
    assertEquals(YELLOW, all(layout(classes + "implements change(removed, yellow) aaaaaaaa -> bbbbbbbb"),
        ScenePolygon.class).get(0).fill);
    assertEquals(DiagramStyle.WHITE, all(layout(classes + "extends aaaaaaaa -> bbbbbbbb"),
        ScenePolygon.class).get(0).fill);
  }

  /** A changed multiplicity and a changed label are highlighted, the line is left alone. */
  @Test
  void changedRelationTexts() throws ClassDiagramParseException {
    Scene scene = layout("""
        class A (aaaaaaaa) at(0, 0)
        class B (bbbbbbbb) at(200, 0)
        association aaaaaaaa 1 was(yellow, 0..1) -> * bbbbbbbb "x" was(yellow)
        """);
    assertEquals(2, rectanglesFilled(scene, YELLOW).size());
    assertEquals(DiagramStyle.STROKE_WIDTH, all(scene, ScenePolyline.class).get(0).strokeWidth);
  }

  /** An added note has a frame around its outline, and the scene has room for it. */
  @Test
  void addedNoteFrame() throws ClassDiagramParseException {
    Scene scene = layout("note change(added, yellow) at(0, 0) \"hi\"");
    ScenePolygon frame = all(scene, ScenePolygon.class).get(0);
    assertEquals(YELLOW, frame.stroke);
    assertEquals(null, frame.fill);
    assertEquals(DiagramStyle.FRAME_STROKE_WIDTH, frame.strokeWidth);
    assertEquals(-HALF_FRAME, scene.x);
  }

  /** An added anchor line has a thick line in the strong color below its dashed line, like an added relation. */
  @Test
  void addedAnchorLineHighlight() throws ClassDiagramParseException {
    Scene scene = layout("""
        class A (aaaaaaaa) at(0, 0)
        note (bbbbbbbb) at(0, 100) "hi"
        anchor change(added, yellow) bbbbbbbb -- aaaaaaaa
        """);
    List<ScenePolyline> lines = all(scene, ScenePolyline.class);
    ScenePolyline highlight = lines.get(0);
    ScenePolyline dashed = lines.get(lines.size() - 1);
    assertEquals(YELLOW, highlight.stroke);
    assertEquals(DiagramStyle.RELATION_HIGHLIGHT_WIDTH, highlight.strokeWidth);
    assertEquals(false, highlight.dashed);
    assertEquals(true, dashed.dashed);
    assertEquals(DiagramStyle.STROKE, dashed.stroke);
    assertEquals(dashed.xs.length, highlight.xs.length);
    assertEquals(0, strikes(scene).size());
  }

  /** A removed anchor line is veiled, has a cross on its line and the strong color below it, like a removed relation. */
  @Test
  void removedAnchorLineCross() throws ClassDiagramParseException {
    Scene scene = layout("""
        class A (aaaaaaaa) at(0, 0)
        note (bbbbbbbb) at(0, 100) "hi"
        anchor change(removed, yellow) bbbbbbbb -- aaaaaaaa
        """);
    List<ScenePolyline> lines = all(scene, ScenePolyline.class);
    assertEquals(YELLOW, lines.get(0).stroke);
    assertEquals(DiagramStyle.VEILED_LINE, lines.get(lines.size() - 1).stroke);
    assertTrue(lines.get(lines.size() - 1).dashed);
    assertEquals(2, strikes(scene).size());
  }

  /** An anchor line which no change set marked has no highlight, even if its note is marked: the note says it all. */
  @Test
  void plainAnchorLineWithoutHighlight() throws ClassDiagramParseException {
    Scene scene = layout("""
        class A (aaaaaaaa) at(0, 0)
        note (bbbbbbbb) change(added, yellow) at(0, 100) "hi"
        anchor bbbbbbbb -- aaaaaaaa
        """);
    assertEquals(1, all(scene, ScenePolyline.class).size());
  }

  /** A diagram without marks has no frames, highlights or strikes. */
  @Test
  void unmarkedDiagramPlain() throws ClassDiagramParseException {
    Scene scene = layout("class A (aaaaaaaa) at(0, 0) { x }\nnote at(100, 0) \"n\"");
    assertEquals(0, scene.x);
    assertEquals(1, all(scene, SceneRectangle.class).size());
    assertFalse(all(scene, SceneText.class).stream().anyMatch(text -> text.fill != null));
  }
}
