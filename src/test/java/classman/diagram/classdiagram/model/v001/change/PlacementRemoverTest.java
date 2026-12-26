package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import org.junit.jupiter.api.Test;

import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.canonical;
import static classman.diagram.classdiagram.model.v001.change.ResolvedDiagrams.placementsRemoved;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Hiding or deleting a class in the stored text of a diagram: what hangs on its place goes, notes stay. */
class PlacementRemoverTest {
  private static final String SOURCE = """
      class A (aaaaaaaa)
      class B (bbbbbbbb)
      class C (cccccccc)
      association (11111111) aaaaaaaa -- bbbbbbbb
      class L (eeeeeeee)
      assocclass (f0000004) eeeeeeee -- 11111111
      association (22222222) bbbbbbbb -- cccccccc
      note (a0000001) "on A"
      note (a0000002) "on relation of A"
      note (a0000003) "on survivor"
      anchor (f0000001) a0000001 -- aaaaaaaa
      anchor (f0000002) a0000002 -- 11111111
      anchor (f0000003) a0000003 -- 22222222
      """;

  /** The class goes with its relations, their links and the anchor lines which lead to any of them. The notes stay. */
  @Test
  void classGoesWithWhatHangsOnIt() throws ClassDiagramParseException {
    String expected = """
        class B (bbbbbbbb)
        class C (cccccccc)
        class L (eeeeeeee)
        association (22222222) bbbbbbbb -- cccccccc
        note (a0000001) "on A"
        note (a0000002) "on relation of A"
        note (a0000003) "on survivor"
        anchor (f0000003) a0000003 -- 22222222
        """;
    assertEquals(canonical(expected), placementsRemoved(SOURCE, "aaaaaaaa"));
  }

  /** A relation goes alone, with its link and the anchor lines to it, and leaves the classes at its ends. */
  @Test
  void relationGoesAlone() throws ClassDiagramParseException {
    String expected = SOURCE.replace("association (11111111) aaaaaaaa -- bbbbbbbb\n", "")
        .replace("assocclass (f0000004) eeeeeeee -- 11111111\n", "")
        .replace("anchor (f0000002) a0000002 -- 11111111\n", "");
    assertEquals(canonical(expected), placementsRemoved(SOURCE, "11111111"));
  }

  /** A class which is only the association class of a relation goes alone, the relation stays. */
  @Test
  void associationClassLeavesItsRelation() throws ClassDiagramParseException {
    String expected = SOURCE.replace("class L (eeeeeeee)\n", "")
        .replace("assocclass (f0000004) eeeeeeee -- 11111111\n", "");
    assertEquals(canonical(expected), placementsRemoved(SOURCE, "eeeeeeee"));
  }

  /** Something which isn't placed in the diagram changes nothing. */
  @Test
  void unknownIdChangesNothing() throws ClassDiagramParseException {
    assertEquals(canonical(SOURCE), placementsRemoved(SOURCE, "99999999"));
  }

  /** A dependency which ends at an attribute of a class which goes is taken along, though the attribute is not named. */
  @Test
  void dependencyOnMemberGoes() throws ClassDiagramParseException {
    String source = """
        class A (aaaaaaaa)
        class B (bbbbbbbb) {
          -x (b1b1b1b1) : int
        }
        dependency (33333333) aaaaaaaa -> b1b1b1b1
        """;
    assertEquals(canonical("class A (aaaaaaaa)"), placementsRemoved(source, "bbbbbbbb"));
  }
}
