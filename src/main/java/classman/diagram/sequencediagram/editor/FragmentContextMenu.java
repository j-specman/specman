package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.Can;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.StyleMenuEntry;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import java.awt.geom.Point2D;
import java.util.function.UnaryOperator;

/** The menu of a fragment: the submenu with all operators, of which the one of the fragment is marked, the submenu for its
 * stereotype, the entries to
 * add an operand, and to remove or move the one which the menu was asked at, and the style of the fragment. An entry which
 * doesn't fit right now is there but can't be chosen, and its tooltip says why. */
class FragmentContextMenu extends JPopupMenu {

  /** @param at the point where the menu was asked for: the operand which it is in is the one which the entries for
   * removing and moving an operand are about
   * @param stylePicker asks the user for a style, given a copy of the one to start from, and gives null if the user
   * doesn't choose one
   * @param showDiagram shows the diagram as the editing has it now */
  FragmentContextMenu(SequenceDiagramEditing editing, FragmentModel_V001 fragment, Point2D at,
                      SequenceTextEditor textEditor, EditorTexts texts,
                      UnaryOperator<ElementStyleModel_V001> stylePicker, Runnable showDiagram) {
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
    add(StereotypeMenu.of(editing, fragment, textEditor, texts, showDiagram));
    addSeparator();
    OperandModel_V001 operand = editing.operandAt(fragment, at);
    add(entry(texts.get("menu.fragment.operand.add"), editing.canAddOperand(fragment), () -> editing.addOperand(fragment),
      showDiagram));
    add(entry(texts.get("menu.fragment.operand.remove"), editing.canRemoveOperand(fragment, operand),
      () -> editing.removeOperand(fragment, operand), showDiagram));
    add(entry(texts.get("menu.fragment.operand.up"), editing.canMoveOperand(fragment, operand, true),
      () -> editing.moveOperand(fragment, operand, true), showDiagram));
    add(entry(texts.get("menu.fragment.operand.down"), editing.canMoveOperand(fragment, operand, false),
      () -> editing.moveOperand(fragment, operand, false), showDiagram));
    addSeparator();
    add(new StyleMenuEntry(texts, fragment.style, editing.canChangeStyle(fragment), stylePicker,
      chosen -> editing.setStyle(fragment, chosen), showDiagram));
  }

  private static JMenuItem entry(String label, Can can, Runnable action, Runnable showDiagram) {
    JMenuItem item = new JMenuItem(label);
    can.applyTo(item);
    item.addActionListener(e -> {
      action.run();
      showDiagram.run();
    });
    return item;
  }
}
