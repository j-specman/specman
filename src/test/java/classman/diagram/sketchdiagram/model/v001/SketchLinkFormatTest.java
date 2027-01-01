package classman.diagram.sketchdiagram.model.v001;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sketchdiagram.model.v001.change.SketchElementDeleter_V001;
import classman.diagram.sketchdiagram.model.v001.change.SketchSourceMarks_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramSerializer_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The text of a link in a sketch diagram, which a line can be glued to as to an icon, and how a change set tracks it. */
class SketchLinkFormatTest {
  private static final SketchDiagramParser_V001 PARSER = new SketchDiagramParser_V001();
  private static final SketchDiagramSerializer_V001 SERIALIZER = new SketchDiagramSerializer_V001();
  private static final String DIAGRAM_LINK =
    "link (c1c1c1c1) at(40, 30) <<sketchdiagram>> \"classman://#bbbbbbbb,Anmeldemaske\"\n";

  private static String diagram(String elements) {
    return "sketchdiagram {\n" + elements + "\n}";
  }

  private static List<LinkModel_V001> links(SketchDiagramModel_V001 model) {
    return model.allElements().stream().filter(LinkModel_V001.class::isInstance).map(LinkModel_V001.class::cast).toList();
  }

  private static AbstractElementModel_V001 element(SketchDiagramModel_V001 model, String id) {
    return model.allElements().stream().filter(element -> id.equals(element.id)).findFirst().orElse(null);
  }

  /** Every part of a link to a diagram is read. */
  @Test
  void diagramLink() throws SketchDiagramParseException {
    LinkModel_V001 link = links(PARSER.parse(diagram("link (c1c1c1c1) change(added, yellow) at(40, 30) "
      + "<<sketchdiagram>> \"classman://#bbbbbbbb,Anmeldemaske\""))).get(0);

    assertEquals("c1c1c1c1", link.id);
    assertEquals("yellow", link.change.changeSet);
    assertEquals(40, link.x);
    assertEquals(30, link.y);
    assertEquals("sketchdiagram", link.stereotype);
    assertEquals("classman://#bbbbbbbb,Anmeldemaske", link.url);
    assertNull(link.name);
  }

  /** The writer gives back what the reader took, also for a link in a group. */
  @Test
  void writtenAsRead() throws SketchDiagramParseException {
    String other = "link at(300, 30) \"http://example.org\" \"Example\"\n";
    String source = diagram(DIAGRAM_LINK + "group {\n" + other + "}");

    String written = SERIALIZER.serialize(PARSER.parse(source));

    assertTrue(written.contains("    " + DIAGRAM_LINK), written);
    assertTrue(written.contains("        " + other), written);
  }

  /** A line is glued to a link by its ID, as to an icon, and the line is written back the same way. */
  @Test
  void lineGluedToLink() throws SketchDiagramParseException {
    String source = diagram(DIAGRAM_LINK + "box (b1b1b1b1) at(0, 0) size(10, 10)\nline from c1c1c1c1@25% to b1b1b1b1\n");

    SketchDiagramModel_V001 model = PARSER.parse(source);

    LineModel_V001 line = (LineModel_V001) model.elements.get(2);
    assertEquals("c1c1c1c1", line.start.shapeId);
    assertEquals(25, line.start.percent);
    assertTrue(SERIALIZER.serialize(model).contains("    line from c1c1c1c1@25% to b1b1b1b1\n"));
  }

  /** A diagram which is called like the keyword has to be quoted, and the writer does that. */
  @Test
  void diagramNamedLinkIsQuoted() throws SketchDiagramParseException {
    String written = SERIALIZER.serialize(PARSER.parse("sketchdiagram \"link\" {\n}"));

    assertTrue(written.contains("sketchdiagram \"link\""), written);
    assertEquals("link", PARSER.parse(written).name);
  }

  /** The place is required, and the URL must be usable. */
  @Test
  void placeAndUrlAreChecked() {
    assertThrows(SketchDiagramParseException.class, () -> PARSER.parse(diagram("link \"http://example.org\"")));
    assertThrows(SketchDiagramParseException.class, () -> PARSER.parse(diagram("link at(0, 0) \"\"")));
    assertThrows(SketchDiagramParseException.class, () -> PARSER.parse(diagram("link at(0, 0) \"classman://#12\"")));
  }

  /** Accepting removes a removed link and the line glued to it, rejecting drops an added link with its line. */
  @Test
  void acceptedAndRejected() throws SketchDiagramParseException {
    String source = diagram("link (c1c1c1c1) change(removed, blue) at(0, 0) \"http://a\"\n"
      + "link (c2c2c2c2) change(added, blue) at(0, 50) \"http://b\"\n"
      + "line from c1c1c1c1 to (5, 5)\nline from c2c2c2c2 to (5, 5)\n");
    SketchSourceMarks_V001 marks = new SketchSourceMarks_V001();

    SketchDiagramModel_V001 accepted = PARSER.parse(marks.accepted(source, "blue"));
    SketchDiagramModel_V001 rejected = PARSER.parse(marks.rejected(source, "blue"));

    assertEquals(List.of("c2c2c2c2"), links(accepted).stream().map(link -> link.id).toList());
    assertEquals(List.of("c1c1c1c1"), links(rejected).stream().map(link -> link.id).toList());
    assertEquals(1, accepted.allElements().stream().filter(LineModel_V001.class::isInstance).count());
    assertEquals(1, rejected.allElements().stream().filter(LineModel_V001.class::isInstance).count());
  }

  /** Renaming a change set renames the mark of a link. */
  @Test
  void renamed() throws SketchDiagramParseException {
    String source = diagram("link (c1c1c1c1) change(added, blue) at(0, 0) \"http://a\"");

    SketchDiagramModel_V001 model = PARSER.parse(new SketchSourceMarks_V001().renamed(source, "blue", "green"));

    assertEquals("green", element(model, "c1c1c1c1").change.changeSet);
  }

  /** Deleting a link takes the lines which are glued to it along. */
  @Test
  void deletedLink() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = PARSER.parse(diagram("link (c1c1c1c1) at(0, 0) \"http://a\"\n"
      + "line from c1c1c1c1 to (5, 5)\n"));

    new SketchElementDeleter_V001().delete(model, element(model, "c1c1c1c1"));

    assertEquals(0, model.allElements().size());
  }
}
