package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ProblemIcon;
import classman.diagram.common.render.SceneVectorImage;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Links go through the clipboard with the other elements, also into a model which does not have the diagram they lead
 * to: there the link shows the problem icon. */
class SketchLinkCopyPasteTest {
  private static final double HIT = 4;
  private static final String SOURCE = """
      sketchdiagram (a1b2c3d4) {
          box (b0b0b0b1) at(0, 0) size(100, 60) "Box"
          link (c1c1c1c1) at(300, 300) <<classdiagram>> "classman://#bbbbbbbb,Kunden"
          line (d1d1d1d1) from b0b0b0b1 to c1c1c1c1
      }""";

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open(String source) throws Exception {
    host = new RecordingSketchEditorHost(source);
    return new SketchDiagramEditing(source, host, new Random(1));
  }

  private SketchDiagramModel_V001 written() throws SketchDiagramParseException {
    return new SketchDiagramParser_V001().parse(host.source());
  }

  private static boolean hasProblemIcon(SketchDiagramEditing editing) {
    for (AbstractSceneElement element : editing.scene().elements) {
      if (element instanceof SceneVectorImage image && image.image == ProblemIcon.get()) {
        return true;
      }
    }
    return false;
  }

  /** What is selected with its link goes into the clip, and comes back as a copy which has IDs of its own, a line to the
   * copy of the link included. */
  @Test
  void linkIsCopiedAndPasted() throws Exception {
    SketchDiagramEditing editing = open(SOURCE);
    editing.selectAllElements();
    SketchClip clip = editing.clipOfSelection();

    assertTrue(clip.source.contains("classman://#bbbbbbbb,Kunden"), clip.source);
    assertTrue(editing.paste(clip.source));

    List<LinkModel_V001> links = written().links();
    assertEquals(2, links.size());
    assertEquals(links.get(0).url, links.get(1).url);
    assertNotEquals(links.get(0).id, links.get(1).id);
    List<LineModel_V001> lines = written().allElements().stream().filter(LineModel_V001.class::isInstance)
      .map(LineModel_V001.class::cast).toList();
    assertEquals(2, lines.size());
    assertEquals(links.get(1).id, lines.get(1).end.shapeId);
  }

  /** A link alone can be copied and pasted, and the copy is next to the original, not hidden behind it. */
  @Test
  void linkAloneIsCopied() throws Exception {
    SketchDiagramEditing editing = open(SOURCE);
    Point2D onLink = new Point2D.Double(editing.linkAreas().get(0).frame.getCenterX(),
      editing.linkAreas().get(0).frame.getCenterY());
    editing.press(onLink, HIT, 6);
    editing.endDrag();

    assertTrue(editing.paste(editing.clipOfSelection().source));

    List<LinkModel_V001> links = written().links();
    assertEquals(2, links.size());
    assertNotEquals(links.get(0).x, links.get(1).x);
    assertNotNull(links.get(1).id);
  }

  /** Pasted into a model which has not the diagram, the link shows the problem icon instead of the kind of the diagram. */
  @Test
  void linkToMissingDiagramShowsProblemIcon() throws Exception {
    SketchDiagramEditing source = open(SOURCE);
    source.selectAllElements();
    String clip = source.clipOfSelection().source;
    host = new RecordingSketchEditorHost("sketchdiagram (e1e1e1e1) {\n}");
    host.linkTargets = id -> false;
    SketchDiagramEditing target = new SketchDiagramEditing(host.source(), host, new Random(2));

    assertTrue(target.paste(clip));

    assertTrue(hasProblemIcon(target));
  }
}
