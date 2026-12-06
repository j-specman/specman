package classman.sequencediagram.editor;

import classman.common.editor.DropdownArrowButton;
import classman.common.editor.EditorTexts;
import classman.sequencediagram.model.v001.FragmentOperator_V001;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.util.List;
import java.util.function.Consumer;

/** The button of the palette for a fragment. It shows the operator which the fragment is drawn with, which is the last
 * one the user chose, and has a small arrow at its corner, which opens a menu with the common operators. The others are
 * set at a fragment which exists, once the editor can do that. */
class FragmentToolButton extends DropdownArrowButton {
  static final List<FragmentOperator_V001> OPERATORS = List.of(FragmentOperator_V001.ALT, FragmentOperator_V001.OPT,
    FragmentOperator_V001.LOOP, FragmentOperator_V001.PAR, FragmentOperator_V001.BREAK, FragmentOperator_V001.CRITICAL,
    FragmentOperator_V001.NEG, FragmentOperator_V001.GROUP);

  private final EditorTexts texts;
  private final Consumer<FragmentOperator_V001> chosen;
  private FragmentOperator_V001 current = OPERATORS.get(0);

  /** @param toggled is run with the operator when the button itself is pressed
   * @param chosen is run with the operator which the user chose in the menu */
  FragmentToolButton(EditorTexts texts, Consumer<FragmentOperator_V001> toggled, Consumer<FragmentOperator_V001> chosen) {
    this.texts = texts;
    this.chosen = chosen;
    setFocusable(false);
    setToolTipText(texts.get("palette.create.fragment"));
    addActionListener(e -> toggled.accept(current));
    showCurrent();
  }

  private void showCurrent() {
    setText(labelOf(current));
  }

  private String labelOf(FragmentOperator_V001 operator) {
    return texts.get("palette.label.fragment") + " " + operator.keyword;
  }

  @Override
  protected List<String> possibleTexts() {
    return OPERATORS.stream().map(this::labelOf).toList();
  }

  @Override
  protected void openMenu() {
    JPopupMenu menu = new JPopupMenu();
    for (FragmentOperator_V001 operator : OPERATORS) {
      JMenuItem item = new JMenuItem(operator.keyword);
      item.addActionListener(e -> choose(operator));
      menu.add(item);
    }
    menu.show(this, getWidth(), 0);
  }

  private void choose(FragmentOperator_V001 operator) {
    current = operator;
    showCurrent();
    chosen.accept(operator);
  }
}
