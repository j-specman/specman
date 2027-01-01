package classman.diagram.classdiagram.render;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import org.junit.jupiter.api.Test;

import static classman.diagram.classdiagram.render.SceneTestHelper.layout;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** A diagram with links opens and looks as it does without them: links are read and kept, but nothing draws them yet. */
class ClassLinkPassiveTest {
  private static final String CLASSES = "class A (aaaaaaaa) at(60, 60) width=100\n";
  private static final String LINKS = "link (c1c1c1c1) at(300, 300) <<classdiagram>> \"classman://#bbbbbbbb,Kunden\"\n"
    + "link at(400, 300) \"http://example.org\" \"Example\"\n";

  /** The scene of a diagram with links is the one of the diagram without them. */
  @Test
  void sceneIsTheOneWithoutLinks() throws ClassDiagramParseException {
    ClassDiagramScene without = layout(CLASSES);
    ClassDiagramScene with = layout(LINKS + CLASSES);

    assertEquals(without.elements.size(), with.elements.size());
    assertEquals(without.width, with.width);
    assertEquals(without.height, with.height);
  }
}
