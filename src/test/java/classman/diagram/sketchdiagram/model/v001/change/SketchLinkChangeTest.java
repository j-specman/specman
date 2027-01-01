package classman.diagram.sketchdiagram.model.v001.change;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A link of a sketch diagram is tracked as a whole: its creation and its deletion. A line glued to a link goes when
 * the link goes. */
class SketchLinkChangeTest {
  private static final String MARKED = """
      sketchdiagram {
          link (c0000001) at(0, 0) "http://plain"
          link (c0000002) change(added, blue) at(0, 0) "http://added"
          link (c0000003) change(removed, blue) at(0, 0) "http://removed"
          link (c0000004) change(added, pink) at(0, 0) "http://other-set"
          line (e0000001) from c0000003 to (5, 5)
          line (e0000002) from c0000002 to (5, 5)
      }
      """;

  private final SketchChangeResolver_V001 resolver = new SketchChangeResolver_V001();

  private static SketchDiagramModel_V001 marked() throws SketchDiagramParseException {
    return new SketchDiagramParser_V001().parse(MARKED);
  }

  private static List<String> linkIds(SketchDiagramModel_V001 model) {
    return model.links().stream().map(link -> link.id).toList();
  }

  private static List<String> allIds(SketchDiagramModel_V001 model) {
    return model.allElements().stream().map(element -> element.id).toList();
  }

  private static LinkModel_V001 link(SketchDiagramModel_V001 model, String id) {
    return model.links().stream().filter(link -> id.equals(link.id)).findFirst().orElseThrow();
  }

  private static AbstractElementModel_V001 element(SketchDiagramModel_V001 model, String id) {
    return model.allElements().stream().filter(element -> id.equals(element.id)).findFirst().orElseThrow();
  }

  /** Accepting keeps an added link, drops a removed one with the line glued to it and leaves other change sets alone. */
  @Test
  void accepted() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = marked();

    resolver.accept(model, "blue");

    assertEquals(List.of("c0000001", "c0000002", "c0000004"), linkIds(model));
    assertNull(link(model, "c0000002").change);
    assertEquals("pink", link(model, "c0000004").change.changeSet);
    assertEquals(List.of("c0000001", "c0000002", "c0000004", "e0000002"), allIds(model));
  }

  /** Rejecting drops an added link with the line glued to it and keeps a removed one without its mark. */
  @Test
  void rejected() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = marked();

    resolver.reject(model, "blue");

    assertEquals(List.of("c0000001", "c0000003", "c0000004"), linkIds(model));
    assertNull(link(model, "c0000003").change);
    assertEquals(List.of("c0000001", "c0000003", "c0000004", "e0000001"), allIds(model));
  }

  /** Renaming a change set renames the marks of the links. */
  @Test
  void renamed() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = marked();

    new SketchChangeSetRenamer_V001().rename(model, "blue", "green");

    assertEquals("green", link(model, "c0000002").change.changeSet);
    assertEquals("green", link(model, "c0000003").change.changeSet);
    assertEquals("pink", link(model, "c0000004").change.changeSet);
  }

  /** With tracking a link which a change set added is gone at once with its line, any other is marked as removed. */
  @Test
  void deletedWhileTracking() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = marked();
    SketchElementDeleter_V001 deleter = new SketchElementDeleter_V001();

    deleter.delete(model, element(model, "c0000002"), "blue");
    deleter.delete(model, element(model, "c0000001"), "blue");

    assertEquals(List.of("c0000001", "c0000003", "c0000004"), linkIds(model));
    assertTrue(link(model, "c0000001").isRemoved());
    assertTrue(!allIds(model).contains("e0000002"));
  }
}
