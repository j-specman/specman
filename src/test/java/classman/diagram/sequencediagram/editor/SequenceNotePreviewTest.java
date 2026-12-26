package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.SceneText;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceNotePreviewTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String STRONG = "#ffee00";

  private final SequenceDiagramRenderer renderer =
    new SequenceDiagramRenderer(changeSet -> STRONG, "Can't be drawn");

  private static ElementStyleModel_V001 style(String fill, String lineColor) {
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = fill;
    style.lineColor = lineColor;
    return style;
  }

  private static <T> List<T> all(Scene scene, Class<T> type) {
    return scene.elements.stream().filter(type::isInstance).map(type::cast).toList();
  }

  /** Without a change set the preview is the plain note in the style. */
  @Test
  void plainNoteInTheStyle() {
    Scene scene = SequenceNotePreview.scene(renderer, style("#336699", "#cc0000"), null);

    ScenePolygon outline = all(scene, ScenePolygon.class).get(0);
    assertEquals("#336699", outline.fill);
    assertEquals("#cc0000", outline.stroke);
    assertEquals(2, all(scene, ScenePolygon.class).size(), "outline and fold, no frame");
  }

  /** With a change set the note has the frame of an added note, in the strong color, below the note. */
  @Test
  void markedNoteHasTheFrame() {
    Scene plain = SequenceNotePreview.scene(renderer, style("#336699", null), null);
    Scene marked = SequenceNotePreview.scene(renderer, style("#336699", null), "yellow");

    ScenePolygon frame = all(marked, ScenePolygon.class).get(0);
    assertNull(frame.fill);
    assertEquals(STRONG, frame.stroke);
    assertTrue(marked.width > plain.width, "the frame reaches out of the note");
    assertTrue(all(marked, SceneText.class).size() >= all(plain, SceneText.class).size());
  }
}
