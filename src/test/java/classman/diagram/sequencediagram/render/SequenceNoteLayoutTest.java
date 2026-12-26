package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.FontFamily_V001;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.TextFont;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.NOTE_COLUMN_GAP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.NOTE_STACK_GAP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceNoteLayoutTest {
  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private SequenceDiagramLayout layout(String elements) throws SequenceDiagramParseException {
    return new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE)
      .laidOut(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  /** A note with a position has its top left corner there, and the width it was given. */
  @Test
  void noteAtItsPosition() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("note at(300, 90) width=100 \"x\"");

    NoteArea area = layout.noteAreas.get(0);
    assertEquals(300, area.frame.x);
    assertEquals(90, area.frame.y);
    assertEquals(100, area.frame.width);
    assertTrue(area.frame.contains(area.textArea));
  }

  /** The notes without a position stand one below the other from the top, right of everything else. */
  @Test
  void stackRightOfEverything() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline A at(40)\nnote width=100 \"x\"\nnote width=100 \"y\"");

    double column = layout.lifelineAreas.get(0).head.getMaxX() + NOTE_COLUMN_GAP;
    NoteArea first = layout.noteAreas.get(0);
    NoteArea second = layout.noteAreas.get(1);
    assertEquals(column, first.frame.x);
    assertEquals(0, first.frame.y);
    assertEquals(column, second.frame.x);
    assertEquals(first.frame.height + NOTE_STACK_GAP, second.frame.y);
  }

  /** A note with a position counts for the column as well. */
  @Test
  void stackRightOfPlacedNote() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("lifeline A at(40)\nnote at(500, 10) width=100 \"x\"\nnote \"y\"");

    assertEquals(600 + NOTE_COLUMN_GAP, layout.noteAreas.get(1).frame.x);
  }

  /** Where a note stands in the source makes no difference for its place, and it doesn't push the messages. */
  @Test
  void notesDontMoveMessages() throws SequenceDiagramParseException {
    String lifelines = "lifeline A (aaaaaaa1) at(40)\nlifeline B (bbbbbbb1) at(240)\n";
    String message = "message aaaaaaa1 -> bbbbbbb1 \"hi\"\n";
    SequenceDiagramLayout without = layout(lifelines + message);
    SequenceDiagramLayout with = layout(lifelines + "note at(100, 20) \"x\"\n" + message);

    assertEquals(without.messageAreas.get(0).arrowY, with.messageAreas.get(0).arrowY);
  }

  /** The scene covers a note which is far off, and a diagram of notes only has no lifeline tail. */
  @Test
  void boundsCoverNotes() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("note at(300, 90) width=100 \"x\"");

    assertEquals(300, layout.scene.x);
    assertEquals(90, layout.scene.y);
    assertEquals(100, layout.scene.width);
    assertEquals(layout.noteAreas.get(0).frame.height, layout.scene.height);
  }

  /** The note which is drawn last is found first, and a point beside every note finds none. */
  @Test
  void noteAtPoint() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("note at(10, 10) width=100 \"x\"\nnote at(50, 20) width=100 \"y\"");

    assertSame(layout.noteAreas.get(1), layout.noteAreaAt(new Point2D.Double(60, 30), 0));
    assertSame(layout.noteAreas.get(0), layout.noteAreaAt(new Point2D.Double(12, 12), 0));
    assertNull(layout.noteAreaAt(new Point2D.Double(400, 400), 3));
  }

  private static <T> List<T> all(SequenceDiagramLayout layout, Class<T> type) {
    return layout.scene.elements.stream().filter(type::isInstance).map(type::cast).toList();
  }

  /** The style of a note reaches its outline, its fold and its text. */
  @Test
  void styleReachesTheScene() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("note at(0, 0) style(fill=\"#336699\", textcolor=\"#102030\", "
      + "linecolor=\"#cc0000\", font=CourierPrime, fontsize=16) \"hello\"");

    List<ScenePolygon> polygons = all(layout, ScenePolygon.class);
    assertEquals("#336699", polygons.get(0).fill);
    assertEquals("#cc0000", polygons.get(0).stroke);
    assertEquals("#cc0000", polygons.get(1).stroke, "the fold");
    SceneText text = all(layout, SceneText.class).get(0);
    assertEquals("#102030", text.fill);
    assertEquals(new TextFont(FontFamily_V001.COURIER, 16), text.font);
  }

  /** A larger font makes the note larger, and each note is measured in its own font. */
  @Test
  void fontSizeChangesTheBox() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("note at(0, 0) \"hello\"\nnote at(200, 0) style(fontsize=20) \"hello\"");

    assertTrue(layout.noteAreas.get(1).frame.height > layout.noteAreas.get(0).frame.height);
  }
}
