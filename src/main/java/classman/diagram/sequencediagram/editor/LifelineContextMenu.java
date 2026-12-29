package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.Can;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.ShowInModelMenuItem;
import classman.diagram.common.editor.StyleMenuEntry;
import classman.diagram.common.editor.TaggedValueMenuEntry;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** The menu of a lifeline: the submenu for its stereotype, typing its type or choosing a class of the host for it, adding a tagged value, which is typed into its place in the
 * head right away, ending the lifeline with a destroy, which the entry switches, and its style. An entry which doesn't
 * fit the lifeline right now is there but can't be chosen, and its tooltip says why. */
class LifelineContextMenu extends JPopupMenu {

  /** @param stylePicker asks the user for a style, given a copy of the one to start from, and gives null if the user
   * doesn't choose one
   * @param modelTypeChooser lets the user choose a class of the host as type of the lifeline, only offered if the host
   * has classes
   * @param showDiagram shows the diagram as the editing has it now */
  LifelineContextMenu(SequenceDiagramEditing editing, LifelineModel_V001 lifeline, SequenceTextEditor textEditor,
                      EditorTexts texts, UnaryOperator<ElementStyleModel_V001> stylePicker,
                      Consumer<LifelineModel_V001> modelTypeChooser, Runnable showDiagram) {
    add(StereotypeMenu.of(editing, lifeline, textEditor, texts, showDiagram));
    add(entry(texts.get("menu.lifeline.type"), editing.canChangeTypeOf(lifeline),
      () -> textEditor.startLifelineType(lifeline)));
    if (!editing.classesOfHost().isEmpty()) {
      add(entry(texts.get("menu.lifeline.type.model"), editing.canChangeTypeOf(lifeline),
        () -> modelTypeChooser.accept(lifeline)));
    }
    add(TaggedValueMenuEntry.of(texts, editing.canAddTaggedValueTo(lifeline), editing.offeredTagKeys(lifeline),
      key -> textEditor.startNewTaggedValueWithKey(lifeline, key), () -> textEditor.startNewTaggedValue(lifeline)));
    add(endEntry(editing, lifeline, texts, showDiagram));
    add(new StyleMenuEntry(texts, lifeline.style, editing.canChangeStyle(lifeline), stylePicker,
      chosen -> editing.setStyle(lifeline, chosen), showDiagram));
    if (editing.canShowInModel()) {
      addSeparator();
      add(ShowInModelMenuItem.of(texts, editing::showSelectionInModel));
    }
  }

  /** The entry which ends the lifeline with a destroy and takes it away again: checked while the lifeline is ended by
   * its destroy, and it can't be chosen for a lifeline which a delete message has ended. */
  private static JMenuItem endEntry(SequenceDiagramEditing editing, LifelineModel_V001 lifeline,
                                    EditorTexts texts, Runnable showDiagram) {
    JCheckBoxMenuItem item = new JCheckBoxMenuItem(texts.get("menu.lifeline.end"));
    item.setSelected(editing.hasDestroy(lifeline));
    editing.canEndLifeline(lifeline).applyTo(item);
    item.addActionListener(e -> {
      editing.endLifeline(lifeline);
      showDiagram.run();
    });
    return item;
  }

  private static JMenuItem entry(String label, Can can, Runnable action) {
    JMenuItem item = new JMenuItem(label);
    can.applyTo(item);
    item.addActionListener(e -> action.run());
    return item;
  }
}
