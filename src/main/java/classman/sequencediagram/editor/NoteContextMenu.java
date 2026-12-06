package classman.sequencediagram.editor;

import classman.common.editor.EditorTexts;
import classman.common.editor.StyleMenuEntry;
import classman.common.model.v001.ElementStyleModel_V001;
import classman.sequencediagram.model.v001.SequenceNoteModel_V001;

import javax.swing.JPopupMenu;
import java.util.function.UnaryOperator;

/** The menu of a note: its style. The entry can't be chosen if a change set has removed the note, and its tooltip says
 * why. */
class NoteContextMenu extends JPopupMenu {

  /** @param stylePicker asks the user for a style, given a copy of the one to start from, and gives null if the user
   * doesn't choose one
   * @param showDiagram shows the diagram as the editing has it now */
  NoteContextMenu(SequenceDiagramEditing editing, SequenceNoteModel_V001 note, EditorTexts texts,
                  UnaryOperator<ElementStyleModel_V001> stylePicker, Runnable showDiagram) {
    add(new StyleMenuEntry(texts, note.style, editing.canChangeStyle(note), stylePicker,
      chosen -> editing.setStyle(note, chosen), showDiagram));
  }
}
