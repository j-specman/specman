package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.VectorImage;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The tool tip over an icon which shows the problem icon, without a window. */
class IconProblemTipTest {
  private static final String SOURCE = "sketchdiagram {\n"
    + "  icon (a1a1a1a1) at(0, 0) size(24, 24) \"Save\"\n"
    + "  icon (a2a2a2a2) at(100, 0) size(24, 24) \"Plain\"\n"
    + "  icon (a3a3a3a3) at(200, 0) size(24, 24) \"Calendar\"\n"
    + "}";

  private IconProblemTip open() throws Exception {
    RecordingSketchEditorHost host = new RecordingSketchEditorHost(SOURCE);
    VectorImage image = VectorImage.of("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 10 10\"><rect width=\"10\" height=\"10\"/></svg>");
    host.resolver = name -> "Plain".equals(name) ? new StereotypeLook("x", null)
      : "Calendar".equals(name) ? new StereotypeLook("", image) : null;
    return new IconProblemTip(new SketchDiagramEditing(SOURCE, host), new EditorTexts(Locale.ENGLISH));
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  /** The tip names the stereotype which the host does not know. */
  @Test
  void unknownStereotype() throws Exception {
    assertEquals("Unknown meta tag or stereotype: Save", open().at(at(10, 10)));
  }

  /** The tip names the stereotype which has no icon. */
  @Test
  void stereotypeWithoutIcon() throws Exception {
    assertEquals("Meta tag or stereotype without an icon: Plain", open().at(at(110, 10)));
  }

  /** An icon which shows its picture, and empty space, have no tip. */
  @Test
  void noTipWithoutProblem() throws Exception {
    IconProblemTip tip = open();

    assertNull(tip.at(at(210, 10)));
    assertNull(tip.at(at(60, 10)));
  }
}
