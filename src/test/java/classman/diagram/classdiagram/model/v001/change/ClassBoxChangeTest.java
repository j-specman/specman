package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import org.junit.jupiter.api.Test;

import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.accepted;
import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.canonical;
import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.deleted;
import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.rejected;
import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.renamed;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** A box of a class diagram is tracked like a note: its creation, its deletion and the change of its text. */
class ClassBoxChangeTest {
  private static final String PLACE = "at(0, 0) size(100, 50)";

  /** An added box stays when accepted, and goes when rejected. */
  @Test
  void addedBox() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa)\nbox (b0000001) change(added, yellow) " + PLACE + " \"Billing\"";

    assertEquals(canonical("class A (aaaaaaaa)\nbox (b0000001) " + PLACE + " \"Billing\""), accepted(source, "yellow"));
    assertEquals(canonical("class A (aaaaaaaa)"), rejected(source, "yellow"));
  }

  /** A removed box goes when accepted and stays when rejected. */
  @Test
  void removedBox() throws ClassDiagramParseException {
    String source = "box (b0000001) change(removed, yellow) " + PLACE + "\nbox (b0000002) " + PLACE;

    assertEquals(canonical("box (b0000002) " + PLACE), accepted(source, "yellow"));
    assertEquals(canonical("box (b0000001) " + PLACE + "\nbox (b0000002) " + PLACE), rejected(source, "yellow"));
  }

  /** A changed text keeps the new text when accepted and gets the old one back when rejected. */
  @Test
  void changedText() throws ClassDiagramParseException {
    String source = "box (b0000001) " + PLACE + " \"Fees\" was(yellow, \"Billing\")";

    assertEquals(canonical("box (b0000001) " + PLACE + " \"Fees\""), accepted(source, "yellow"));
    assertEquals(canonical("box (b0000001) " + PLACE + " \"Billing\""), rejected(source, "yellow"));
  }

  /** The marks of a box follow the renaming of its change set. */
  @Test
  void renamedChangeSet() throws ClassDiagramParseException {
    assertEquals(canonical("box (b0000001) change(added, blue) " + PLACE + " \"T\" was(blue, \"S\")"),
        renamed("box (b0000001) change(added, yellow) " + PLACE + " \"T\" was(yellow, \"S\")", "yellow", "blue"));
  }

  /** Deleting a box without change tracking takes it out, and under change tracking marks it as removed. */
  @Test
  void deletedBox() throws ClassDiagramParseException {
    String source = "class A (aaaaaaaa)\nbox (b0000001) " + PLACE;

    assertEquals(canonical("class A (aaaaaaaa)"), deleted(source, "b0000001"));
    assertEquals(canonical("class A (aaaaaaaa)\nbox (b0000001) change(removed, yellow) " + PLACE),
        deleted(source, "b0000001", "yellow"));
  }
}
