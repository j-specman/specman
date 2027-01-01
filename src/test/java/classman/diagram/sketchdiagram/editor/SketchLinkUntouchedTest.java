package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Work on the shapes of a diagram leaves its links as they are, the editor can't see them yet. */
class SketchLinkUntouchedTest {
  private static final String LINK = "link (c1c1c1c1) at(300, 300) <<sketchdiagram>> \"classman://#bbbbbbbb,Maske\"";

  /** A new text for a box changes nothing about the link. */
  @Test
  void linkSurvivesWorkOnShapes() throws Exception {
    String source = "sketchdiagram (a1b2c3d4) {\n    " + LINK + "\n    box (b0b0b0b1) at(0, 0) size(100, 60) \"Old\"\n}";
    RecordingSketchEditorHost host = new RecordingSketchEditorHost(source);
    SketchDiagramEditing editing = new SketchDiagramEditing(source, host, new Random(1));
    AbstractShapeModel_V001 box = editing.shapeAt(new Point2D.Double(50, 30));

    editing.setText(box, "New");

    String written = host.history.get(host.reportedCount());
    assertTrue(written.contains(LINK), written);
    assertTrue(written.contains("\"New\""), written);
  }
}
