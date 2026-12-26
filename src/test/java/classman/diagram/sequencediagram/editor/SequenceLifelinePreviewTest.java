package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceLifelinePreviewTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String STRONG = "#ffee00";

  private final SequenceDiagramRenderer renderer = new SequenceDiagramRenderer(changeSet -> STRONG, "Can't be drawn",
    Map.of("red", new StereotypeLook("Red", null).withColors("#ff0000", "#00ff00", "#0000ff"))::get);

  private static ElementStyleModel_V001 style(String fill, String lineColor) {
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = fill;
    style.lineColor = lineColor;
    return style;
  }

  private static <T> List<T> all(Scene scene, Class<T> type) {
    return scene.elements.stream().filter(type::isInstance).map(type::cast).toList();
  }

  /** Without a change set the preview is the plain head in the style, with its dashed line in the line color. */
  @Test
  void plainHeadInTheStyle() {
    Scene scene = SequenceLifelinePreview.scene(renderer, style("#336699", "#cc0000"), null,
      LifelineKind_V001.LIFELINE, null);

    SceneRectangle box = all(scene, SceneRectangle.class).get(0);
    assertEquals("#336699", box.fill);
    assertEquals("#cc0000", box.stroke);
    assertEquals(1, all(scene, SceneRectangle.class).size(), "the box, no frame");
  }

  /** An actor is shown as the figure, whose head has the fill. */
  @Test
  void actorFigureInTheStyle() {
    Scene scene = SequenceLifelinePreview.scene(renderer, style("#336699", "#cc0000"), null,
      LifelineKind_V001.ACTOR, null);

    assertEquals("#336699", all(scene, ScenePolygon.class).get(0).fill);
    assertTrue(all(scene, SceneRectangle.class).isEmpty());
  }

  /** The stereotype of the lifeline gives the preview the colors of its configuration, which the style overrides. */
  @Test
  void stereotypeColorsShow() {
    Scene scene = SequenceLifelinePreview.scene(renderer, style(null, "#cc0000"), null, LifelineKind_V001.LIFELINE,
      ":red");

    SceneRectangle box = all(scene, SceneRectangle.class).get(0);
    assertEquals("#ff0000", box.fill);
    assertEquals("#cc0000", box.stroke);
  }

  /** With a change set the lifeline has the frame of an added lifeline, in the strong color. */
  @Test
  void markedHeadHasTheFrame() {
    Scene plain = SequenceLifelinePreview.scene(renderer, style("#336699", null), null, LifelineKind_V001.LIFELINE,
      null);
    Scene marked = SequenceLifelinePreview.scene(renderer, style("#336699", null), "yellow",
      LifelineKind_V001.LIFELINE, null);

    SceneRectangle frame = all(marked, SceneRectangle.class).get(0);
    assertNull(frame.fill);
    assertEquals(STRONG, frame.stroke);
    assertTrue(marked.width > plain.width, "the frame reaches out of the head");
  }
}
