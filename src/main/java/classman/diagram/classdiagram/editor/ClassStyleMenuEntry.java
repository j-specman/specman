package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.StyleMenuEntry;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;

import java.util.function.UnaryOperator;

/** The entry *Style...* of the menus of a class, note or relation: the shared entry, with what the editing says about
 * the element. */
final class ClassStyleMenuEntry {

  private ClassStyleMenuEntry() {
  }

  /** @param stylePicker asks the user for a style, given a copy of the one to start from, and gives null if the user
   * doesn't choose one
   * @param showDiagram shows the diagram as the editing has it now */
  static StyleMenuEntry of(DiagramEditing editing, AbstractDiagramElementModel_V001 element, EditorTexts texts,
                           UnaryOperator<ElementStyleModel_V001> stylePicker, Runnable showDiagram) {
    return new StyleMenuEntry(texts, element.style, editing.canChangeStyle(element), stylePicker,
      chosen -> editing.setStyle(element, chosen), showDiagram);
  }
}
