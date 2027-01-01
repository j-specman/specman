package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.Scene;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A diagram with links opens and looks as it does without them: links are read and kept, but nothing draws them yet. */
class SeqLinkPassiveTest {
  private static final String LIFELINES =
    "lifeline Alpha (aaaaaaaa) at(60)\nlifeline Beta (bbbbbbbb) at(260)\nmessage aaaaaaaa -> bbbbbbbb \"call\"\n";
  private static final String LINKS = "link (c1c1c1c1) at(300, 300) <<sequencediagram>> \"classman://#dddddddd,Bestellung\"\n"
    + "link at(400, 300) \"http://example.org\" \"Example\"\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private Scene scene(String elements) throws SequenceDiagramParseException {
    return new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE)
      .layout(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  /** The scene of a diagram with links is the one of the diagram without them. */
  @Test
  void sceneIsTheOneWithoutLinks() throws SequenceDiagramParseException {
    Scene without = scene(LIFELINES);
    Scene with = scene(LINKS + LIFELINES);

    assertEquals(without.elements.size(), with.elements.size());
    assertEquals(without.width, with.width);
    assertEquals(without.height, with.height);
  }
}
