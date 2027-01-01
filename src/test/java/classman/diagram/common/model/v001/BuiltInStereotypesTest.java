package classman.diagram.common.model.v001;

import org.junit.jupiter.api.Test;

import java.util.List;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The built-in stereotypes of the links to diagrams are named like the kinds of diagram. */
class BuiltInStereotypesTest {
  /** The names are the keywords of the kinds, because the sanitizer sets a stereotype from the kind of the target. */
  @Test
  void namedLikeTheKinds() {
    assertEquals(List.of(CLASS_KIND, SEQUENCE_KIND, SKETCH_KIND), BuiltInStereotypes_V001.names());
  }

  /** Only those three are built in. */
  @Test
  void onlyThoseAreBuiltIn() {
    assertTrue(BuiltInStereotypes_V001.isBuiltIn("classdiagram"));
    assertFalse(BuiltInStereotypes_V001.isBuiltIn("Entity"));
  }
}
