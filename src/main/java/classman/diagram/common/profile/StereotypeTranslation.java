package classman.diagram.common.profile;

import classman.diagram.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.diagram.common.model.v001.change.StereotypeSlot_V001;
import classman.model.v001.shared.StereotypeReference_V001;

/** Translates the stereotypes of a diagram between the file and the editor, for every form of diagram which has
 * stereotypes. The file names a stereotype of the profile by its ID, <<Entity>> (7b2f90c1), so that a rename in the
 * profile doesn't break it. The editor and the renderer only know a reference to a configuration by name,
 * <<:Entity>>. A stereotype which the profile doesn't know stays as it is, so nothing is lost. */
public class StereotypeTranslation {
  private final StereotypeProfile profile;
  private final AbstractStereotypeReferences_V001<?> references;

  /** @param references says which elements of the form of diagram have stereotypes */
  public StereotypeTranslation(StereotypeProfile profile, AbstractStereotypeReferences_V001<?> references) {
    this.profile = profile;
    this.references = references;
  }

  /** @return the source as the editor gets it: the stereotypes of the profile are references to the current name */
  public String toEditor(String fileSource) {
    return references.withStereotypes(fileSource, this::asReference);
  }

  /** @return the source as it is stored: references to a stereotype of the profile name its ID */
  public String fromEditor(String editorSource) {
    return references.withStereotypes(editorSource, this::asProfileStereotype);
  }

  private void asReference(StereotypeSlot_V001 stereotype) {
    String id = stereotype.id();
    String name = id == null ? null : profile.nameOf(id);
    if (name != null) {
      stereotype.setText(StereotypeReference_V001.textOf(name));
      stereotype.setId(null);
    }
    else if (id != null && references.dropsIdOfUnknownStereotype()) {
      stereotype.setId(null);
    }
  }

  private void asProfileStereotype(StereotypeSlot_V001 stereotype) {
    String text = stereotype.text();
    if (text == null || !StereotypeReference_V001.isReference(text)) {
      return;
    }
    String name = StereotypeReference_V001.nameOf(text);
    String id = profile.idOf(name);
    if (id != null) {
      stereotype.setText(name);
      stereotype.setId(id);
    }
  }
}
