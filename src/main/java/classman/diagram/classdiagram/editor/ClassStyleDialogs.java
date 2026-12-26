package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.NoteModel_V001;
import classman.diagram.classdiagram.render.ClassDiagramStyle;
import classman.diagram.classdiagram.render.DiagramRenderer;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.ElementStyleDialog;
import classman.diagram.common.editor.StandardColors;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StyleProperty_V001;

import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Window;
import java.util.List;

/** The style dialogs of the class diagram: the shared dialog with what is specific for a class, a note or a relation,
 * its parts, its standard colors and its preview. The preview of a class is a class with three attributes and the
 * stereotype of the class, so that the colors of the configuration which the stereotype may refer to show in the
 * preview and are what "default" means. The preview of a note is a note with a short text, the one of a relation,
 * which has no background, a relation between two classes. */
final class ClassStyleDialogs {

  private ClassStyleDialogs() {
  }

  /** @return the dialog for the kind of element */
  static ElementStyleDialog forElement(Component parent, AbstractDiagramElementModel_V001 element,
                                       ElementStyleModel_V001 start, DiagramRenderer renderer,
                                       List<String> changeSets, EditorTexts texts) {
    Window owner = SwingUtilities.getWindowAncestor(parent);
    if (element instanceof NoteModel_V001) {
      return new ElementStyleDialog(owner, start, renderer.changePalette(), changeSets, texts,
        "style.dialog.title.note", StyleProperty_V001.ALL, StandardColors.NOTE,
        (style, changeSet) -> NotePreview.scene(renderer, style, changeSet));
    }
    if (element instanceof AbstractRelationModel_V001) {
      return new ElementStyleDialog(owner, start, renderer.changePalette(), changeSets, texts,
        "style.dialog.title.relation", StyleProperty_V001.WITHOUT_FILL, StandardColors.RELATION,
        (style, changeSet) -> RelationPreview.scene(renderer, style, changeSet));
    }
    String stereotype = element instanceof ClassModel_V001 box ? box.stereotype : null;
    return new ElementStyleDialog(owner, start, renderer.changePalette(), changeSets, texts,
      "style.dialog.title.class", StyleProperty_V001.ALL,
      StandardColors.forStereotype(ClassDiagramStyle.CLASS_FILL, renderer.stereotypeLookOf(stereotype)),
      (style, changeSet) -> ClassPreview.scene(renderer, style, changeSet, stereotype));
  }
}
