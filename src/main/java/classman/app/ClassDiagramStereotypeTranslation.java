package classman.app;

import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.model.v001.shared.StereotypeReference_V001;

/** Translates the stereotypes of a class diagram between the file and the editor. The file names the stereotype of the
 * profile by its ID, <<Entity>> (7b2f90c1), so that a rename in the profile doesn't break it. The editor only knows
 * references to a configuration by name, <<:Entity>>. A stereotype which the profile doesn't know stays as it is, so
 * nothing is lost. */
class ClassDiagramStereotypeTranslation {
  private final ProfileStereotypes profile;
  private final SourceRewriter_V001 rewriter = new SourceRewriter_V001();

  ClassDiagramStereotypeTranslation(ProfileStereotypes profile) {
    this.profile = profile;
  }

  /** @return the source as the editor gets it: the stereotypes of the profile are references to the current name */
  String toEditor(String fileSource) {
    return rewriter.rewritten(fileSource, model -> model.classes().forEach(this::asReference));
  }

  /** @return the source as it is stored: references to a stereotype of the profile name its ID */
  String fromEditor(String editorSource) {
    return rewriter.rewritten(editorSource, model -> model.classes().forEach(this::asProfileStereotype));
  }

  private void asReference(ClassModel_V001 box) {
    String name = box.stereotypeId == null ? null : profile.nameOf(box.stereotypeId);
    if (name != null) {
      box.stereotype = StereotypeReference_V001.textOf(name);
      box.stereotypeId = null;
    }
  }

  private void asProfileStereotype(ClassModel_V001 box) {
    if (box.stereotype == null || !StereotypeReference_V001.isReference(box.stereotype)) {
      return;
    }
    String name = StereotypeReference_V001.nameOf(box.stereotype);
    String id = profile.idOf(name);
    if (id != null) {
      box.stereotype = name;
      box.stereotypeId = id;
    }
  }
}
