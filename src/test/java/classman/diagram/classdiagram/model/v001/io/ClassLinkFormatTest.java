package classman.diagram.classdiagram.model.v001.io;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The text of a link in a class diagram: an icon with a name which leads to a URL. */
class ClassLinkFormatTest {
  private static final ClassDiagramParser_V001 PARSER = new ClassDiagramParser_V001();
  private static final ClassDiagramSerializer_V001 SERIALIZER = new ClassDiagramSerializer_V001();
  private static final String DIAGRAM_LINK =
    "link (c1c1c1c1) at(40, 30) <<sequencediagram>> \"classman://#bbbbbbbb,Konto eroeffnen\"\n";

  private static String diagram(String elements) {
    return "classdiagram {\n" + elements + "\n}";
  }

  private static LinkModel_V001 parseLink(String element) throws ClassDiagramParseException {
    return PARSER.parse(diagram(element)).links().get(0);
  }

  /** Every part of a link to a diagram is read. */
  @Test
  void diagramLink() throws ClassDiagramParseException {
    LinkModel_V001 link = parseLink("link (c1c1c1c1) change(added, yellow) at(40, -30) <<sequencediagram>> "
      + "\"classman://#bbbbbbbb,Konto eroeffnen\"");

    assertEquals("c1c1c1c1", link.id);
    assertEquals(ChangeType_V001.ADDED, link.change.type);
    assertEquals(40, link.x);
    assertEquals(-30, link.y);
    assertEquals("sequencediagram", link.stereotype);
    assertEquals("classman://#bbbbbbbb,Konto eroeffnen", link.url);
    assertNull(link.name);
  }

  /** Any other URL is read as it is, with the name behind it, and needs no ID and no stereotype. */
  @Test
  void otherUrl() throws ClassDiagramParseException {
    LinkModel_V001 link = parseLink("link at(300, 30) \"http://example.org/a?b=c#d\" \"Example\"");

    assertNull(link.id);
    assertNull(link.stereotype);
    assertEquals("http://example.org/a?b=c#d", link.url);
    assertEquals("Example", link.name);
  }

  /** The writer gives back what the reader took. */
  @Test
  void writtenAsRead() throws ClassDiagramParseException {
    String other = "link at(300, 30) \"http://example.org\" \"Example\"\n";

    String written = SERIALIZER.serialize(PARSER.parse(diagram(DIAGRAM_LINK + other)));

    assertTrue(written.contains("    " + DIAGRAM_LINK), written);
    assertTrue(written.contains("    " + other), written);
  }

  /** Links keep their place among the other elements. */
  @Test
  void amongOtherElements() throws ClassDiagramParseException {
    ClassDiagramModel_V001 model = PARSER.parse(diagram("link at(0, 0) \"http://a\"\nclass A\n"
      + "link at(5, 5) \"http://b\"\nbox at(0, 0) width=100"));

    assertEquals(2, model.links().size());
    assertEquals("http://b", model.links().get(1).url);
    assertEquals(1, model.classes().size());
    assertEquals(1, model.freeBoxes().size());
  }

  /** An anchor line which starts at the ID of a link is read and written like one which starts at a note. */
  @Test
  void anchorLineFromLink() throws ClassDiagramParseException {
    String source = diagram(DIAGRAM_LINK + "class Book (04de91aa)\nanchor c1c1c1c1 -- 04de91aa\n");

    ClassDiagramModel_V001 model = PARSER.parse(source);

    AnchorLineModel_V001 line = model.anchorLines().get(0);
    assertEquals("c1c1c1c1", line.startId);
    assertEquals("04de91aa", line.targetId);
    assertTrue(SERIALIZER.serialize(model).contains("    anchor c1c1c1c1 -- 04de91aa\n"));
  }

  /** The new word is no reserved word for attributes, methods and types. */
  @Test
  void wordStaysUsableInMembers() throws ClassDiagramParseException {
    ClassDiagramModel_V001 model = PARSER.parse(diagram("class A {\n  link : link\n  link(link: link) : link\n}"));

    assertEquals("link", model.classes().get(0).attributes.get(0).name);
    assertEquals("link", model.classes().get(0).methods.get(0).name);
  }

  /** A class which is called like the keyword has to be quoted, and the writer does that. */
  @Test
  void classNamedLinkIsQuoted() throws ClassDiagramParseException {
    String written = SERIALIZER.serialize(PARSER.parse(diagram("class \"link\"")));

    assertTrue(written.contains("class \"link\""), written);
    assertEquals("link", PARSER.parse(written).classes().get(0).name);
  }

  /** The place is required. */
  @Test
  void placeIsRequired() {
    assertThrows(ClassDiagramParseException.class, () -> parseLink("link \"http://example.org\""));
  }

  /** The URL must not be empty, and a link to a diagram of the document needs its ID. */
  @Test
  void badUrls() {
    assertThrows(ClassDiagramParseException.class, () -> parseLink("link at(0, 0) \"\""));
    assertThrows(ClassDiagramParseException.class, () -> parseLink("link at(0, 0) \"classman://#12\""));
  }

  /** The reader doesn't judge the stereotype: the sanitizer sets it from the target. */
  @Test
  void anyStereotypeIsRead() throws ClassDiagramParseException {
    assertEquals("whatever", parseLink("link at(0, 0) <<whatever>> \"classman://#bbbbbbbb,A\"").stereotype);
  }

  /** A comment sign in the URL is no comment, because the URL is a string. */
  @Test
  void slashesInUrl() throws ClassDiagramParseException {
    assertEquals("http://example.org", parseLink("link at(0, 0) \"http://example.org\" // a comment").url);
  }
}
