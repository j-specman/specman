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

  private static final String LINK = "link (c1c1c1c1) at(0, 0) " + TARGET;

  /** A link which hangs on a removed class only goes with it when the removal is accepted, and stays when it is rejected. */
  @Test
  void linkGoesWithItsOnlyTarget() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa) change(removed, yellow)\n" + LINK + "\nanchor c1c1c1c1 -- aaaaaaaa";

    assertEquals(canonical(""), accepted(source, "yellow"));
    assertEquals(canonical("class A (aaaaaaaa)\n" + LINK + "\nanchor c1c1c1c1 -- aaaaaaaa"), rejected(source, "yellow"));
  }

  /** A link which hangs on another class as well stays, and only its line to the removed class goes. */
  @Test
  void linkWithOtherTargetStays() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa) change(removed, yellow)\nclass B (bbbbbbbb)\n" + LINK
      + "\nanchor c1c1c1c1 -- aaaaaaaa\nanchor c1c1c1c1 -- bbbbbbbb";

    assertEquals(canonical("class B (bbbbbbbb)\n" + LINK + "\nanchor c1c1c1c1 -- bbbbbbbb"), accepted(source, "yellow"));
  }

  /** A link without any anchor line stays whatever goes. */
  @Test
  void freeLinkStays() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa) change(removed, yellow)\n" + LINK;

    assertEquals(canonical(LINK), accepted(source, "yellow"));
  }

  /** Deleting a class takes the link which hangs on it only, and leaves the one which hangs on more. */
  @Test
  void deletedClassTakesItsLink() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa)\nclass B (bbbbbbbb)\n" + LINK + "\nanchor c1c1c1c1 -- aaaaaaaa\n"
      + "link (c2c2c2c2) at(0, 0) " + TARGET + "\nanchor c2c2c2c2 -- aaaaaaaa\nanchor c2c2c2c2 -- bbbbbbbb";

    assertEquals(canonical("class B (bbbbbbbb)\nlink (c2c2c2c2) at(0, 0) " + TARGET + "\nanchor c2c2c2c2 -- bbbbbbbb"),
      deleted(source, "aaaaaaaa"));
  }

  /** While changes are tracked, the link which goes with its class is marked as removed, with its line. */
  @Test
  void trackedDeletionMarksLink() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa)\n" + LINK + "\nanchor c1c1c1c1 -- aaaaaaaa";

    assertEquals(canonical("class A (aaaaaaaa) change(removed, yellow)\nlink (c1c1c1c1) change(removed, yellow) at(0, 0) "
      + TARGET + "\nanchor change(removed, yellow) c1c1c1c1 -- aaaaaaaa"), deleted(source, "aaaaaaaa", "yellow"));
  }
}
