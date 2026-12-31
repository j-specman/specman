package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.ShapeFormatting;
import classman.diagram.common.editor.shape.ShapeStyleDialog;
import classman.diagram.common.editor.EditorTexts;
import org.junit.jupiter.api.Test;

import javax.swing.JFrame;
import java.awt.GraphicsEnvironment;
import java.awt.geom.Point2D;
import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** The style dialog of the shapes can be built for every kind of shape, also for a text field, which has no standard
 * background. It needs a display, without one the tests are skipped. */
class SketchStyleDialogTest {
  private static final String SOURCE = """
      sketchdiagram {
          box (b0b0b0b1) at(0, 0) size(100, 60)
          text (d0d0d0d1) at(200, 0) width=100 "Hint"
      }""";

  private ShapeStyleDialog dialogForShapeAt(double x, double y) throws Exception {
    RecordingSketchEditorHost host = new RecordingSketchEditorHost(SOURCE);
    SketchDiagramEditing editing = new SketchDiagramEditing(SOURCE, host, new Random(1));
    editing.press(new Point2D.Double(x, y), 4, 6);
    editing.endDrag();
    ShapeFormatting formatting = editing.formattingOfSelection();
    return ShapeStyleDialog.of(new JFrame(), formatting, formatting.first().style.copy(),
        host.renderer().changePalette(), host.renderer()::previewOf, host.changeSets(),
        new EditorTexts(Locale.ENGLISH));
  }

  /** The text field has no standard background, the dialog shows it as transparent. */
  @Test
  void dialogOfTextFieldCanBeBuilt() throws Exception {
    assumeFalse(GraphicsEnvironment.isHeadless());

    assertNotNull(dialogForShapeAt(250, 8));
  }

  @Test
  void dialogOfBoxCanBeBuilt() throws Exception {
    assumeFalse(GraphicsEnvironment.isHeadless());

    assertNotNull(dialogForShapeAt(50, 30));
  }
}
