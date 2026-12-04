package classman.sequencediagram.editor;

import classman.common.editor.EditorTexts;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.FragmentOperator_V001;

import javax.swing.JMenu;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;

/** The menu of a fragment: the submenu with all operators, of which the one of the fragment is marked. */
class FragmentContextMenu extends JPopupMenu {

  /** @param showDiagram shows the diagram as the editing has it now */
  FragmentContextMenu(SequenceDiagramEditing editing, FragmentModel_V001 fragment, EditorTexts texts,
                      Runnable showDiagram) {
    JMenu operators = new JMenu(texts.get("menu.fragment.operator"));
    for (FragmentOperator_V001 operator : FragmentOperator_V001.values()) {
      JRadioButtonMenuItem item = new JRadioButtonMenuItem(operator.keyword, operator == fragment.operator);
      item.addActionListener(e -> {
        editing.setOperator(fragment, operator);
        showDiagram.run();
      });
      operators.add(item);
    }
    add(operators);
  }
}
