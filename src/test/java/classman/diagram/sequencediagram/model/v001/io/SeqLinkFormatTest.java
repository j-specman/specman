package classman.diagram.sequencediagram.model.v001.io;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The text of a link in a sequence diagram: an icon with a name which leads to a URL. */
class SeqLinkFormatTest {
  private static final SequenceDiagramParser_V001 PARSER = new SequenceDiagramParser_V001();
  private static final SequenceDiagramSerializer_V001 SERIALIZER = new SequenceDiagramSerializer_V001();
  private static final String DIAGRAM_LINK =
    "link (c1c1c1c1) at(40, 30) <<classdiagram>> \"classman://#bbbbbbbb,Kunden\"\n";

  private static String diagram(String elements) {
    return "sequencediagram {\n" + elements + "\n}";
  }

  private static LinkModel_V001 parseLink(String element) throws SequenceDiagramParseException {
    return PARSER.parse(diagram(element)).links().get(0);
  }

  /** Every part of a link to a diagram is read. */
  @Test
  void diagramLink() throws SequenceDiagramParseException {
    LinkModel_V001 link = parseLink("link (c1c1c1c1) change(removed, blue) at(40, 30) <<classdiagram>> "
      + "\"classman://#bbbbbbbb,Kunden\"");

    assertEquals("c1c1c1c1", link.id);
    assertEquals(ChangeType_V001.REMOVED, link.change.type);
    assertEquals(40, link.x);
    assertEquals(30, link.y);
    assertEquals("classdiagram", link.stereotype);
    assertEquals("classman://#bbbbbbbb,Kunden", link.url);
    assertNull(link.name);
  }

  /** Any other URL is read as it is, with the name behind it. */
  @Test
  void otherUrl() throws SequenceDiagramParseException {
    LinkModel_V001 link = parseLink("link at(300, 30) \"http://example.org\" \"Example\"");

    assertNull(link.id);
    assertEquals("Example", link.name);
  }

  /** The writer gives back what the reader took. */
  @Test
  void writtenAsRead() throws SequenceDiagramParseException {
    String other = "link at(300, 30) \"http://example.org\" \"Example\"\n";

    String written = SERIALIZER.serialize(PARSER.parse(diagram(DIAGRAM_LINK + other)));

    assertTrue(written.contains("    " + DIAGRAM_LINK), written);
    assertTrue(written.contains("    " + other), written);
  }

  /** An anchor line which starts at the ID of a link is read and written like one which starts at a note. */
  @Test
  void anchorLineFromLink() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = PARSER.parse(diagram(DIAGRAM_LINK + "lifeline A (11111111)\n"
      + "anchor c1c1c1c1 -- 11111111\n"));

    AnchorLineModel_V001 line = model.anchorLines().get(0);
    assertEquals("c1c1c1c1", line.startId);
    assertEquals("11111111", line.targetId);
    assertTrue(SERIALIZER.serialize(model).contains("    anchor c1c1c1c1 -- 11111111\n"));
  }

  /** A lifeline which is called like the keyword has to be quoted, and the writer does that. */
  @Test
  void lifelineNamedLinkIsQuoted() throws SequenceDiagramParseException {
    String written = SERIALIZER.serialize(PARSER.parse(diagram("lifeline \"link\" (11111111)")));

    assertTrue(written.contains("lifeline \"link\""), written);
    assertEquals("link", PARSER.parse(written).lifelines().get(0).name);
  }

  /** The new word is no reserved word for a type. */
  @Test
  void wordStaysUsableAsType() throws SequenceDiagramParseException {
    assertEquals("link", PARSER.parse(diagram("lifeline A (11111111) : link")).lifelines().get(0).type);
  }

  /** The place is required, and the URL must be usable. */
  @Test
  void placeAndUrlAreChecked() {
    assertThrows(SequenceDiagramParseException.class, () -> parseLink("link \"http://example.org\""));
    assertThrows(SequenceDiagramParseException.class, () -> parseLink("link at(0, 0) \"\""));
    assertThrows(SequenceDiagramParseException.class, () -> parseLink("link at(0, 0) \"classman://#zz\""));
  }
}
