package classman.diagram.sketchdiagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Accepting, rejecting and renaming the change marks of a sketch diagram in its source. */
class SketchSourceMarksTest {
  private static final String MARKED = """
      sketchdiagram Plan was(blue, Old) (a1b2c3d4) {
          box (b1b1b1b1) change(added, blue) at(0, 0) size(100, 50) "New" was(blue, Old)
          ellipse (e1e1e1e1) change(removed, blue) at(200, 0) size(100, 50)
          text (d1d1d1d1) at(0, 100) width=100 "Hint" was(yellow, Before)
          box (b2b2b2b2) change(added, yellow) at(300, 100) size(100, 50)
      }
      """;

  private final SketchSourceMarks_V001 marks = new SketchSourceMarks_V001();

  private static SketchDiagramModel_V001 parse(String source) throws SketchDiagramParseException {
    return new SketchDiagramParser_V001().parse(source);
  }

  private static AbstractElementModel_V001 element(SketchDiagramModel_V001 model, String id) {
    return model.allElements().stream().filter(element -> id.equals(element.id)).findFirst().orElse(null);
  }

  /** Renaming gives the element marks and text marks of the change set, and the diagram name's, the new name. */
  @Test
  void renamed() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = parse(marks.renamed(MARKED, "blue", "pink"));

    assertEquals("pink", model.nameChange.changeSet);
    assertEquals("pink", element(model, "b1b1b1b1").change.changeSet);
    assertEquals("pink", ((AbstractShapeModel_V001) element(model, "b1b1b1b1")).textChange.changeSet);
    assertEquals("Old", ((AbstractShapeModel_V001) element(model, "b1b1b1b1")).textChange.backup);
    assertEquals("pink", element(model, "e1e1e1e1").change.changeSet);
    assertEquals("yellow", ((AbstractShapeModel_V001) element(model, "d1d1d1d1")).textChange.changeSet);
    assertEquals("yellow", element(model, "b2b2b2b2").change.changeSet);
  }

  /** Accepting keeps what was added and the new texts, drops what was removed, and leaves other change sets alone. */
  @Test
  void accepted() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = parse(marks.accepted(MARKED, "blue"));

    assertEquals("Plan", model.name);
    assertNull(model.nameChange);
    AbstractShapeModel_V001 box = (AbstractShapeModel_V001) element(model, "b1b1b1b1");
    assertNull(box.change);
    assertEquals("New", box.text);
    assertNull(box.textChange);
    assertNull(element(model, "e1e1e1e1"));
    assertEquals("Before", ((AbstractShapeModel_V001) element(model, "d1d1d1d1")).textChange.backup);
    assertEquals("yellow", element(model, "b2b2b2b2").change.changeSet);
  }

  /** Rejecting drops what was added, keeps what was removed and brings the old texts back. */
  @Test
  void rejected() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = parse(marks.rejected(MARKED, "blue"));

    assertEquals("Old", model.name);
    assertNull(model.nameChange);
    assertNull(element(model, "b1b1b1b1"));
    assertNull(element(model, "e1e1e1e1").change);
    assertEquals("yellow", element(model, "b2b2b2b2").change.changeSet);
  }

  /** A text which did not exist before the change is gone again when the change is rejected. */
  @Test
  void rejectedNewText() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = parse(marks.rejected("""
        sketchdiagram {
            text (d1d1d1d1) at(0, 0) width=100 "Hint" was(blue, "")
        }""", "blue"));

    assertNull(((AbstractShapeModel_V001) element(model, "d1d1d1d1")).text);
    assertNull(((AbstractShapeModel_V001) element(model, "d1d1d1d1")).textChange);
  }

  /** A line glued to a box which goes goes with it, and so does a line glued to such a line (a closed one). */
  @Test
  void linesGoWithTheirShape() throws SketchDiagramParseException {
    String source = """
        sketchdiagram {
            box (b1b1b1b1) change(removed, blue) at(0, 0) size(100, 50)
            box (b2b2b2b2) at(300, 0) size(100, 50)
            line (a0a0a0a1) from b1b1b1b1@50% to (200, 200)
            line (a0a0a0a2) from b2b2b2b2@50% to (200, 300)
            line (c0c0c0c1) from (500, 0) via (600, 0) (600, 100) to (500, 0)
            line (a0a0a0a3) from c0c0c0c1@50% to (700, 700)
        }""";

    SketchDiagramModel_V001 accepted = parse(marks.accepted(source, "blue"));
    SketchDiagramModel_V001 rejected = parse(marks.rejected(source, "blue"));

    assertNull(element(accepted, "b1b1b1b1"));
    assertNull(element(accepted, "a0a0a0a1"));
    assertNotNull(element(accepted, "a0a0a0a2"));
    assertEquals(4, accepted.allElements().size());
    assertEquals(6, rejected.allElements().size());
  }

  /** A closed line which goes takes the lines glued to it along. */
  @Test
  void linesGoWithTheirClosedLine() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = parse(marks.accepted("""
        sketchdiagram {
            line (c0c0c0c1) change(removed, blue) from (500, 0) via (600, 0) (600, 100) to (500, 0)
            line (a0a0a0a3) from c0c0c0c1@50% to (700, 700)
            box (b2b2b2b2) at(300, 0) size(100, 50)
        }""", "blue"));

    assertEquals(List.of("b2b2b2b2"), model.allElements().stream().map(element -> element.id).toList());
  }

  /** A group which goes takes its members along, one which has no member left goes too, and one which is left with a
   * single member is dissolved. */
  @Test
  void groups() throws SketchDiagramParseException {
    String source = """
        sketchdiagram {
            group (9f9f9f9f) change(removed, blue) {
                box (b1b1b1b1) change(removed, blue) at(0, 0) size(100, 50)
                box (b2b2b2b2) at(0, 100) size(100, 50)
            }
            group (9f9f9f9e) {
                box (b3b3b3b3) change(removed, blue) at(300, 0) size(100, 50)
            }
            group (9f9f9f9d) {
                box (b4b4b4b4) change(removed, blue) at(300, 100) size(100, 50)
                box (b5b5b5b5) at(300, 200) size(100, 50)
            }
        }""";

    SketchDiagramModel_V001 accepted = parse(marks.accepted(source, "blue"));
    SketchDiagramModel_V001 rejected = parse(marks.rejected(source, "blue"));

    assertEquals(List.of("b5b5b5b5"), accepted.allElements().stream().map(element -> element.id).toList());
    assertEquals(8, rejected.allElements().size());
    assertTrue(rejected.allElements().stream().noneMatch(element -> element.change != null));
    assertTrue(rejected.elements.get(0) instanceof GroupModel_V001);
  }

  /** The members of a group which was added go when the addition is rejected, also those the group's change set did not mark. */
  @Test
  void rejectedGroupTakesItsMembersAlong() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = parse(marks.rejected("""
        sketchdiagram {
            group (9f9f9f9f) change(added, blue) {
                box (b1b1b1b1) at(0, 0) size(100, 50)
            }
            box (b2b2b2b2) at(300, 0) size(100, 50)
        }""", "blue"));

    assertEquals(List.of("b2b2b2b2"), model.allElements().stream().map(element -> element.id).toList());
  }

  /** A group which has only one member left after the resolution is dissolved, the member takes its place. */
  @Test
  void groupWithOneMemberLeftDissolves() throws SketchDiagramParseException {
    String source = """
        sketchdiagram {
            box (b0b0b0b0) at(0, 0) size(100, 50)
            group (9f9f9f9f) {
                box (b1b1b1b1) change(removed, blue) at(0, 100) size(100, 50)
                box (b2b2b2b2) at(0, 200) size(100, 50)
            }
            group (9f9f9f9e) {
                box (b3b3b3b3) change(added, blue) at(300, 100) size(100, 50)
                box (b4b4b4b4) at(300, 200) size(100, 50)
            }
            box (b5b5b5b5) at(300, 0) size(100, 50)
        }""";

    SketchDiagramModel_V001 accepted = parse(marks.accepted(source, "blue"));
    SketchDiagramModel_V001 rejected = parse(marks.rejected(source, "blue"));

    assertEquals(List.of("b0b0b0b0", "b2b2b2b2", "9f9f9f9e", "b3b3b3b3", "b4b4b4b4", "b5b5b5b5"),
        accepted.allElements().stream().map(element -> element.id).toList());
    assertEquals(List.of("b0b0b0b0", "9f9f9f9f", "b1b1b1b1", "b2b2b2b2", "b4b4b4b4", "b5b5b5b5"),
        rejected.allElements().stream().map(element -> element.id).toList());
  }

  /** A group which loses members in a group, and ends with one member, is dissolved level by level. */
  @Test
  void nestedGroupsDissolve() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = parse(marks.accepted("""
        sketchdiagram {
            group (9f9f9f9f) {
                group (9f9f9f9e) {
                    box (b1b1b1b1) change(removed, blue) at(0, 0) size(100, 50)
                    box (b2b2b2b2) at(0, 100) size(100, 50)
                }
                box (b3b3b3b3) change(removed, blue) at(300, 0) size(100, 50)
            }
        }""", "blue"));

    assertEquals(List.of("b2b2b2b2"), model.allElements().stream().map(element -> element.id).toList());
  }

  /** A group with one member which the change set did not touch stays as it is. */
  @Test
  void untouchedGroupWithOneMemberStays() throws SketchDiagramParseException {
    SketchDiagramModel_V001 model = parse(marks.accepted("""
        sketchdiagram {
            group (9f9f9f9f) {
                box (b1b1b1b1) at(0, 0) size(100, 50)
            }
            box (b2b2b2b2) change(removed, blue) at(300, 0) size(100, 50)
        }""", "blue"));

    assertEquals(List.of("9f9f9f9f", "b1b1b1b1"), model.allElements().stream().map(element -> element.id).toList());
  }

  /** A source without marks of the change set stays as it is, with its formatting, and so does one which can't be read. */
  @Test
  void untouchedSources() {
    String plain = "sketchdiagram   {  box (b1b1b1b1) at(0, 0) size(100, 50)  }";
    String broken = "sketchdiagram { box }";

    assertSame(plain, marks.accepted(plain, "blue"));
    assertSame(plain, marks.rejected(plain, "blue"));
    assertSame(plain, marks.renamed(plain, "blue", "pink"));
    assertSame(broken, marks.accepted(broken, "blue"));
  }
}
