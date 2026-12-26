package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;

import java.util.List;

/** Parses diagram text, lays it out with fixed text widths (10 pixels a character, 20 a line, baseline at 15), and picks
 * parts out of the scene. */
final class SketchLayoutTestSupport {
  static final ChangeColors YELLOW = changeSet -> "yellow".equals(changeSet) ? "#ffff00" : null;

  private static final SketchDiagramParser_V001 PARSER = new SketchDiagramParser_V001();
  private static final SketchDiagramLayouter LAYOUTER = new SketchDiagramLayouter(new FixedTextMeasurer(), YELLOW);

  private SketchLayoutTestSupport() {
  }

  /** Lays out the given elements as the content of a diagram whose icons the host can name. */
  static SketchDiagramLayout layout(String elements, StereotypeResolver icons) throws SketchDiagramParseException {
    return new SketchDiagramLayouter(new FixedTextMeasurer(), YELLOW, icons)
      .laidOut(PARSER.parse("sketchdiagram {\n" + elements + "\n}"));
  }

  /** Lays out the given elements as the content of a diagram. */
  static SketchDiagramLayout layout(String elements) throws SketchDiagramParseException {
    return LAYOUTER.laidOut(PARSER.parse("sketchdiagram {\n" + elements + "\n}"));
  }

  static <T extends AbstractSceneElement> List<T> all(Scene scene, Class<T> type) {
    return scene.elements.stream().filter(type::isInstance).map(type::cast).toList();
  }
}
