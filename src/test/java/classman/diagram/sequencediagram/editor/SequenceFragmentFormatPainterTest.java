package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The format painter with fragments: it picks up the style of a fragment and gives it to fragments, notes and
 * lifelines, and the other way round. */
class SequenceFragmentFormatPainterTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100) style(fill=\"#aabbcc\")\n  lifeline B (22222222) at(240)\n"
    + "  note (aaaaaaa1) at(500, 50) width=100 style(fontsize=16) \"note\"\n"
    + "  fragment (fffffff1) y=150 alt style(fill=\"#ffee00\", linecolor=\"#cc0000\") covers 11111111 22222222 {\n"
    + "    operand (00000001) height=100 { }\n  }\n"
    + "  fragment (fffffff2) y=350 opt covers 11111111 22222222 {\n"
    + "    operand (00000002) height=100 { }\n  }\n"
    + "  fragment (fffffff3) change(removed, yellow) y=550 opt covers 11111111 22222222 {\n"
    + "    operand (00000003) change(removed, yellow) height=100 { }\n  }\n}";
  private static final Point2D IN_NOTE = new Point2D.Double(510, 60);
  private static final Point2D HEAD_OF_A = new Point2D.Double(100, 5);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private SequenceDiagramEditing editing;

  private void open() throws SequenceDiagramParseException {
    editing = new SequenceDiagramEditing(SOURCE, host);
  }

  private Point2D pentagonOf(int index) {
    FragmentArea area = host.renderer().laidOut(editing.model()).fragmentAreas.get(index);
    return new Point2D.Double(area.pentagon.getCenterX(), area.pentagon.getCenterY());
  }

  private ElementStyleModel_V001 styleOfFragment(String id) throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = new SequenceDiagramParser_V001().parse(editing.source()).fragments().stream()
      .filter(candidate -> id.equals(candidate.id)).findFirst().orElseThrow();
    return fragment.style;
  }

  /** A selected fragment can be picked up, and a press on another fragment gives it the style: one operation, the tool
   * is put away, the target is selected. */
  @Test
  void styleOfFragmentPaintedOnFragment() throws SequenceDiagramParseException {
    open();
    editing.selectAt(pentagonOf(0), TOLERANCE);
    assertTrue(editing.canPickUpFormat());
    editing.toggleFormatPainter();
    assertTrue(editing.isFormatPainterArmed());

    editing.paintFormatAt(pentagonOf(1), TOLERANCE);

    assertEquals("#ffee00", styleOfFragment("fffffff2").fill);
    assertEquals("#cc0000", styleOfFragment("fffffff2").lineColor);
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isFormatPainterArmed());
    assertEquals("fffffff2", editing.selectedFragment().id);

    editing.undo();

    assertNull(styleOfFragment("fffffff2").fill);
  }

  /** A fragment with a style gets the standard look back from a plain one. */
  @Test
  void standardStyleTakenBack() throws SequenceDiagramParseException {
    open();
    editing.selectAt(pentagonOf(1), TOLERANCE);
    editing.toggleFormatPainter();

    editing.paintFormatAt(pentagonOf(0), TOLERANCE);

    assertTrue(styleOfFragment("fffffff1").isStandard());
  }

  /** A style picked up at a lifeline or a note reaches a fragment, and the style of a fragment reaches a note. */
  @Test
  void paintedAcrossKinds() throws SequenceDiagramParseException {
    open();
    editing.selectAt(HEAD_OF_A, TOLERANCE);
    editing.toggleFormatPainter();
    editing.paintFormatAt(pentagonOf(1), TOLERANCE);
    assertEquals("#aabbcc", styleOfFragment("fffffff2").fill);

    editing.selectAt(IN_NOTE, TOLERANCE);
    editing.toggleFormatPainter();
    editing.paintFormatAt(pentagonOf(1), TOLERANCE);
    assertEquals(Integer.valueOf(16), styleOfFragment("fffffff2").fontSize);

    editing.selectAt(pentagonOf(0), TOLERANCE);
    editing.toggleFormatPainter();
    editing.paintFormatAt(IN_NOTE, TOLERANCE);
    assertEquals("#cc0000", new SequenceDiagramParser_V001().parse(editing.source()).notes().get(0).style.lineColor);
  }

  /** A fragment which a change set has removed is not painted, and the tool stays armed. */
  @Test
  void removedFragmentIsNotPainted() throws SequenceDiagramParseException {
    open();
    editing.selectAt(pentagonOf(0), TOLERANCE);
    editing.toggleFormatPainter();

    editing.paintFormatAt(pentagonOf(2), TOLERANCE);

    assertTrue(editing.isFormatPainterArmed());
    assertEquals(0, host.reportedCount());
    assertTrue(styleOfFragment("fffffff3").isStandard());
  }
}
