package specman.editarea.image.classman;

import classman.diagram.common.profile.FileStereotypeProfile;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.diagram.common.render.Scene;
import classman.diagram.kind.DiagramKinds;

/** How a diagram out of a model file is shown: its source is as the file has it, and names the stereotypes by ID. The
 * profile of the file knows their looks, so the diagram is drawn by kinds which ask this profile. The picture is the
 * only thing made of the source, the source itself never changes. */
final class ModelFileDiagram {
  private final FileStereotypeProfile profile;
  private final DiagramKinds kinds;

  ModelFileDiagram(FileStereotypeProfile profile) {
    this.profile = profile;
    this.kinds = new DiagramKinds(new SpecmanClassmanServices(profile));
  }

  Scene render(String source) {
    return kinds.render(withStereotypeReferences(source));
  }

  /** The renderer finds the look of a stereotype by a reference to its name. A source which can't be read is passed on
   * as it is, to be drawn as the problem it is. */
  private String withStereotypeReferences(String source) {
    try {
      return new StereotypeTranslation(profile, kinds.kindOf(source).stereotypeReferences()).toEditor(source);
    }
    catch (IllegalArgumentException unreadable) {
      return source;
    }
  }
}
