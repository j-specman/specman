package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import org.junit.jupiter.api.Test;

import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.accepted;
import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.canonical;
import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.deleted;
import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.rejected;
import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.renamed;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** A link of a class diagram is tracked as a whole: its creation and its deletion. Its name is no text of its own. */
class ClassLinkChangeTest {
  private static final String TARGET = "\"classman://#bbbbbbbb,Konto\"";

  /** An added link stays when accepted, and goes when rejected. */
  @Test
  void addedLink() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa)\nlink (c1c1c1c1) change(added, yellow) at(0, 0) <<sequencediagram>> " + TARGET;

    assertEquals(canonical("class A (aaaaaaaa)\nlink (c1c1c1c1) at(0, 0) <<sequencediagram>> " + TARGET),
      accepted(source, "yellow"));
    assertEquals(canonical("class A (aaaaaaaa)"), rejected(source, "yellow"));
  }

  /** A removed link goes when accepted, with the anchor line which starts at it, and stays when rejected. */
  @Test
  void removedLink() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa)\nlink (c1c1c1c1) change(removed, yellow) at(0, 0) " + TARGET
      + "\nanchor c1c1c1c1 -- aaaaaaaa";

    assertEquals(canonical("class A (aaaaaaaa)"), accepted(source, "yellow"));
    assertEquals(canonical("class A (aaaaaaaa)\nlink (c1c1c1c1) at(0, 0) " + TARGET + "\nanchor c1c1c1c1 -- aaaaaaaa"),
      rejected(source, "yellow"));
  }

  /** The marks of a link follow the renaming of its change set. */
  @Test
  void renamedChangeSet() throws ClassDiagramParseException {
    assertEquals(canonical("link (c1c1c1c1) change(added, blue) at(0, 0) " + TARGET),
      renamed("link (c1c1c1c1) change(added, yellow) at(0, 0) " + TARGET, "yellow", "blue"));
  }

  /** A mark of another change set stays as it is. */
  @Test
  void otherChangeSetStays() throws ClassDiagramParseException {
    String source = "link (c1c1c1c1) change(removed, pink) at(0, 0) " + TARGET;

    assertEquals(canonical(source), accepted(source, "yellow"));
  }

  /** Deleting a link without change tracking takes it out, with its anchor line. */
  @Test
  void deletedLink() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa)\nlink (c1c1c1c1) at(0, 0) " + TARGET + "\nanchor c1c1c1c1 -- aaaaaaaa";

    assertEquals(canonical("class A (aaaaaaaa)"), deleted(source, "c1c1c1c1"));
  }

  /** With change tracking the link and its anchor line are marked as removed. */
  @Test
  void deletedLinkWhileTracking() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa)\nlink (c1c1c1c1) at(0, 0) " + TARGET + "\nanchor c1c1c1c1 -- aaaaaaaa";

    assertEquals(canonical("class A (aaaaaaaa)\nlink (c1c1c1c1) change(removed, yellow) at(0, 0) " + TARGET
      + "\nanchor change(removed, yellow) c1c1c1c1 -- aaaaaaaa"), deleted(source, "c1c1c1c1", "yellow"));
  }
}
