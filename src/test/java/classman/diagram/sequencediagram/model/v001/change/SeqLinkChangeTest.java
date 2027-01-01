package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A link of a sequence diagram is tracked as a whole: its creation and its deletion. */
class SeqLinkChangeTest {
  private static final String MARKED = """
      sequencediagram {
          lifeline A (aaaaaaaa)
          link (c0000001) at(0, 0) "http://plain"
          link (c0000002) change(added, blue) at(0, 0) "http://added"
          link (c0000003) change(removed, blue) at(0, 0) "http://removed"
          link (c0000004) change(added, pink) at(0, 0) "http://other-set"
          anchor c0000003 -- aaaaaaaa
      }
      """;

  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

  private static SequenceDiagramModel_V001 marked() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(MARKED);
  }

  private static List<String> ids(SequenceDiagramModel_V001 model) {
    return model.links().stream().map(link -> link.id).toList();
  }

  private static LinkModel_V001 link(SequenceDiagramModel_V001 model, String id) {
    return model.links().stream().filter(link -> id.equals(link.id)).findFirst().orElseThrow();
  }

  /** Accepting keeps an added link, drops a removed one with its anchor line and leaves other change sets alone. */
  @Test
  void accepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.accept(model, "blue");

    assertEquals(List.of("c0000001", "c0000002", "c0000004"), ids(model));
    assertNull(link(model, "c0000002").change);
    assertEquals("pink", link(model, "c0000004").change.changeSet);
    assertTrue(model.anchorLines().isEmpty());
  }

  /** Rejecting drops an added link and keeps a removed one without its mark. */
  @Test
  void rejected() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.reject(model, "blue");

    assertEquals(List.of("c0000001", "c0000003", "c0000004"), ids(model));
    assertNull(link(model, "c0000003").change);
    assertEquals(1, model.anchorLines().size());
  }

  /** Renaming a change set renames the marks of the links. */
  @Test
  void renamed() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    new SequenceChangeSetRenamer_V001().rename(model, "blue", "green");

    assertEquals("green", link(model, "c0000002").change.changeSet);
    assertEquals("green", link(model, "c0000003").change.changeSet);
    assertEquals("pink", link(model, "c0000004").change.changeSet);
  }

  /** With tracking a link which a change set added is gone at once, any other is marked as removed. */
  @Test
  void deletedWhileTracking() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();
    SequenceElementDeleter_V001 deleter = new SequenceElementDeleter_V001();

    deleter.delete(model, link(model, "c0000002"), "blue");
    deleter.delete(model, link(model, "c0000001"), "blue");

    assertEquals(List.of("c0000001", "c0000003", "c0000004"), ids(model));
    assertTrue(link(model, "c0000001").isRemoved());
  }
}
