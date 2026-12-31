package classman.diagram.classdiagram.model.v001.io;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.HorizontalAlign_V001;
import classman.diagram.common.model.v001.shape.LinePattern_V001;
import classman.diagram.common.model.v001.shape.VerticalAlign_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The text of a box in a class diagram: the box of the sketch diagram, below all other parts. */
class ClassBoxFormatTest {
  private static final ClassDiagramParser_V001 PARSER = new ClassDiagramParser_V001();
  private static final ClassDiagramSerializer_V001 SERIALIZER = new ClassDiagramSerializer_V001();

  private static String diagram(String elements) {
    return "classdiagram {\n" + elements + "\n}";
  }

  private static BoxModel_V001 parseBox(String element) throws ClassDiagramParseException {
    return PARSER.parse(diagram(element)).freeBoxes().get(0);
  }

  /** Every part of a box is read as in the sketch diagram. */
  @Test
  void allParts() throws ClassDiagramParseException {
    BoxModel_V001 box = parseBox("box (b1b1b1b1) change(added, yellow) at(40, 30) size(400, 260) radius=12 "
      + "align(left, top) bold italic style(fill=\"#e8f0ff\") line(width=2, dashed, sketchy) \"Billing\" was(yellow, \"Fees\")");

    assertEquals("b1b1b1b1", box.id);
    assertEquals(ChangeType_V001.ADDED, box.change.type);
    assertEquals(40, box.x);
    assertEquals(30, box.y);
    assertEquals(400, box.width);
    assertEquals(260, box.height);
    assertEquals(12, box.radius);
    assertEquals(HorizontalAlign_V001.LEFT, box.align.horizontal);
    assertEquals(VerticalAlign_V001.TOP, box.align.vertical);
    assertTrue(box.bold && box.italic);
    assertEquals("#e8f0ff", box.style.fill);
    assertEquals(2, box.outline.width);
    assertEquals(LinePattern_V001.DASHED, box.outline.pattern);
    assertTrue(box.outline.isSketchy);
    assertEquals("Billing", box.text);
    assertEquals("Fees", box.textChange.backup);
  }

  /** The writer gives back what the reader took, in the canonical order of the parts. */
  @Test
  void writtenAsRead() throws ClassDiagramParseException {
    String source = "box (b1b1b1b1) at(40, 30) size(400, 260) radius=12 align(left, top) bold style(fill=\"#e8f0ff\") "
      + "line(width=2, dashed) \"Billing\"\n";

    String written = SERIALIZER.serialize(PARSER.parse(diagram(source)));

    assertTrue(written.contains("    " + source), written);
  }

  /** Boxes may stand between the other elements, they keep their order among themselves. */
  @Test
  void boxesAnywhereInTheirOrder() throws ClassDiagramParseException {
    ClassDiagramModel_V001 model = PARSER.parse(diagram("box (b0000001) at(0, 0) width=100\nclass A\n"
      + "box (b0000002) at(5, 5) width=100\nclass B"));

    assertEquals(2, model.classes().size());
    assertEquals("b0000001", model.freeBoxes().get(0).id);
    assertEquals("b0000002", model.freeBoxes().get(1).id);
  }

  /** The new words of the box are no reserved words for attributes, methods and types. */
  @Test
  void newWordsStayUsableInMembers() throws ClassDiagramParseException {
    ClassDiagramModel_V001 model = PARSER.parse(diagram(
      "class A {\n  size : line\n  box(radius: bold) : italic\n}"));

    assertEquals("size", model.classes().get(0).attributes.get(0).name);
    assertEquals("box", model.classes().get(0).methods.get(0).name);
  }

  /** A class which is called like a word of the box has to be quoted, and the writer does that. */
  @Test
  void classNamedLikeAWordIsQuoted() throws ClassDiagramParseException {
    ClassDiagramModel_V001 model = PARSER.parse(diagram("class \"box\""));

    String written = SERIALIZER.serialize(model);

    assertTrue(written.contains("class \"box\""), written);
    assertEquals("box", PARSER.parse(written).classes().get(0).name);
  }

  /** The numbers are checked as in the sketch diagram. */
  @Test
  void sizeMustBePositive() {
    assertThrows(ClassDiagramParseException.class, () -> parseBox("box at(0, 0) width=0"));
  }
}
