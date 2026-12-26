package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The style of a fragment: given by the editing as one operation, and the preview of the style dialog. */
class SequenceFragmentStyleTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
    + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=120 \"ok\" {\n    }\n"
    + "    operand (00000002) height=120 {\n    }\n  }\n"
    + "  fragment (fffffff2) change(removed, yellow) y=500 opt covers 11111111 22222222 {\n"
    + "    operand (00000003) change(removed, yellow) height=100 {\n    }\n  }\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private static ElementStyleModel_V001 style(String fill) {
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = fill;
    return style;
  }

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(SOURCE, host);
  }

  private static FragmentModel_V001 fragment(SequenceDiagramEditing editing, String id)
      throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source()).fragments().stream()
      .filter(fragment -> id.equals(fragment.id)).findFirst().orElseThrow();
  }

  /** @return the fragment of the editing itself (not of a copy read from its source), found by selecting its pentagon */
  private FragmentModel_V001 fragmentAt(SequenceDiagramEditing editing, int index) {
    FragmentArea area = host.renderer().laidOut(editing.model()).fragmentAreas.get(index);
    editing.selectAt(new Point2D.Double(area.pentagon.getCenterX(), area.pentagon.getCenterY()), TOLERANCE);
    assertNotNull(editing.selectedFragment());
    return editing.selectedFragment();
  }

  /** A style is one operation which can be undone, and marks nothing, also while changes are tracked. */
  @Test
  void styleSetAsOneOperation() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();

    editing.setStyle(fragmentAt(editing, 0), style("#ffee00"));

    assertEquals("#ffee00", fragment(editing, "fffffff1").style.fill);
    assertNull(fragment(editing, "fffffff1").change);
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(SOURCE, editing.source());
  }

  /** A style which the fragment has already is no operation, and a style without parts gives the standard look back. */
  @Test
  void sameStyleIsNoOperation() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.setStyle(fragmentAt(editing, 0), style("#ffee00"));

    editing.setStyle(fragmentAt(editing, 0), style("#ffee00"));
    assertEquals(1, host.reportedCount());

    editing.setStyle(fragmentAt(editing, 0), new ElementStyleModel_V001());
    assertEquals(2, host.reportedCount());
    assertFalse(editing.source().contains("style("), editing.source());
  }

  /** The fragment keeps a copy of the style, so changing the one which was given doesn't change the fragment. */
  @Test
  void fragmentKeepsACopy() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    ElementStyleModel_V001 given = style("#ffee00");
    editing.setStyle(fragmentAt(editing, 0), given);

    given.fill = "#000000";

    assertEquals("#ffee00", fragment(editing, "fffffff1").style.fill);
  }

  /** A fragment which a change set has removed can't get a style, and says why. */
  @Test
  void removedFragmentHasNoStyle() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    FragmentModel_V001 removed = fragmentAt(editing, 1);

    assertTrue(editing.canChangeStyle(fragmentAt(editing, 0)).can());
    assertFalse(editing.canChangeStyle(removed).can());
    assertFalse(editing.canChangeStyle(removed).whyNot().isEmpty());
    editing.setStyle(fragmentAt(editing, 1), style("#ffee00"));
    assertEquals(0, host.reportedCount());
  }

  /** The preview of the dialog shows a fragment in the style: the pentagon and the operands have the fill. */
  @Test
  void previewShowsTheStyle() {
    Scene scene = SequenceFragmentPreview.scene(host.renderer(), style("#336699"), null, null);

    List<ScenePolygon> pentagons = scene.elements.stream().filter(ScenePolygon.class::isInstance)
      .map(ScenePolygon.class::cast).toList();
    assertEquals("#336699", pentagons.get(0).fill);
    assertTrue(scene.elements.stream().filter(SceneRectangle.class::isInstance).map(SceneRectangle.class::cast)
      .anyMatch(rectangle -> "#336699".equals(rectangle.fill)));
  }

  /** With a change set the fragment is a new one: its operands have the color of the change set, only the pentagon has
   * the fill of the style. */
  @Test
  void previewOfANewFragmentFillsOnlyThePentagon() {
    Scene scene = SequenceFragmentPreview.scene(host.renderer(), style("#336699"), "yellow", null);

    assertEquals("#336699", scene.elements.stream().filter(ScenePolygon.class::isInstance)
      .map(ScenePolygon.class::cast).findFirst().orElseThrow().fill);
    assertFalse(scene.elements.stream().filter(SceneRectangle.class::isInstance).map(SceneRectangle.class::cast)
      .anyMatch(rectangle -> "#336699".equals(rectangle.fill)));
  }
}
