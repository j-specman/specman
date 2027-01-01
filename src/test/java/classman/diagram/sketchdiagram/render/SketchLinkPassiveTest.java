package classman.diagram.sketchdiagram.render;

import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import org.junit.jupiter.api.Test;

import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.layout;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** A diagram with links opens and looks as it does without them: links are read and kept, but nothing draws them yet. */
class SketchLinkPassiveTest {
  private static final String SHAPES = "box (b1b1b1b1) at(10, 10) size(100, 50) \"Box\"\n";
  private static final String LINKS = "link (c1c1c1c1) at(300, 300) <<sketchdiagram>> \"classman://#bbbbbbbb,Maske\"\n"
    + "link at(400, 300) \"http://example.org\" \"Example\"\n";

  /** The scene of a diagram with links is the one of the diagram without them. */
  @Test
  void sceneIsTheOneWithoutLinks() throws SketchDiagramParseException {
    SketchDiagramLayout without = layout(SHAPES);
    SketchDiagramLayout with = layout(LINKS + SHAPES);

    assertEquals(without.scene.elements.size(), with.scene.elements.size());
    assertEquals(without.scene.width, with.scene.width);
    assertEquals(without.scene.height, with.scene.height);
  }
}
