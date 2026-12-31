package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.shape.ShapeFormatting;
import classman.diagram.common.editor.shape.ShapeStyleChoice;
import classman.diagram.common.model.v001.shape.HorizontalAlign_V001;
import classman.diagram.common.model.v001.shape.VerticalAlign_V001;

import javax.swing.ButtonGroup;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The menu of a selected free box: its style, bold and italic, the alignment of its text, and its place in the order of
 * the boxes, which decides which one lies on top. */
class FreeBoxContextMenu extends JPopupMenu {
  private final DiagramEditing editing;
  private final EditorTexts texts;
  private final Runnable showDiagram;

  /** @param stylePicker asks the user for the style and the font look of the box, and gives null if the user cancels
   * @param showDiagram shows the diagram as the editing has it now */
  FreeBoxContextMenu(DiagramEditing editing, EditorTexts texts, Supplier<ShapeStyleChoice> stylePicker,
                     Runnable showDiagram) {
    this.editing = editing;
    this.texts = texts;
    this.showDiagram = showDiagram;
    ShapeFormatting formatting = editing.freeBoxFormatting();
    boolean canChange = editing.canChangeFreeBox();
    add(enabled(styleItem(stylePicker), canChange));
    addSeparator();
    add(enabled(check("menu.sketch.bold", formatting.allBold(), ShapeFormatting::setBold), canChange));
    add(enabled(check("menu.sketch.italic", formatting.allItalic(), ShapeFormatting::setItalic), canChange));
    add(enabled(choice("menu.sketch.align.horizontal", HorizontalAlign_V001.values(), formatting.commonHorizontal(),
      horizontal -> editing.changeFreeBoxFormat(shapes -> shapes.setHorizontal(horizontal))), canChange));
    add(enabled(choice("menu.sketch.align.vertical", VerticalAlign_V001.values(), formatting.commonVertical(),
      vertical -> editing.changeFreeBoxFormat(shapes -> shapes.setVertical(vertical))), canChange));
    addSeparator();
    boolean canOrder = editing.canOrderFreeBox();
    add(order("menu.sketch.tofront", canOrder, FreeBoxOrder.Step.TO_FRONT));
    add(order("menu.sketch.forward", canOrder, FreeBoxOrder.Step.FORWARD));
    add(order("menu.sketch.backward", canOrder, FreeBoxOrder.Step.BACKWARD));
    add(order("menu.sketch.toback", canOrder, FreeBoxOrder.Step.TO_BACK));
  }

  private static <T extends JMenuItem> T enabled(T item, boolean isEnabled) {
    item.setEnabled(isEnabled);
    return item;
  }

  private JMenuItem styleItem(Supplier<ShapeStyleChoice> stylePicker) {
    JMenuItem item = new JMenuItem(texts.get("menu.style"));
    item.addActionListener(e -> {
      ShapeStyleChoice chosen = stylePicker.get();
      if (chosen != null) {
        editing.changeFreeBoxFormat(shapes -> shapes.apply(chosen));
        showDiagram.run();
      }
    });
    return item;
  }

  private JCheckBoxMenuItem check(String textKey, boolean isChecked, BiPredicate<ShapeFormatting, Boolean> set) {
    JCheckBoxMenuItem item = new JCheckBoxMenuItem(texts.get(textKey), isChecked);
    item.addActionListener(e -> {
      editing.changeFreeBoxFormat(shapes -> set.test(shapes, item.isSelected()));
      showDiagram.run();
    });
    return item;
  }

  private JMenuItem order(String textKey, boolean isEnabled, FreeBoxOrder.Step step) {
    JMenuItem item = new JMenuItem(texts.get(textKey));
    item.setEnabled(isEnabled);
    item.addActionListener(e -> {
      editing.orderFreeBox(step);
      showDiagram.run();
    });
    return item;
  }

  /** A submenu with one radio item for each value, the current one marked. */
  private <T extends Enum<T>> JMenu choice(String titleKey, T[] values, T current, Consumer<T> chosen) {
    JMenu menu = new JMenu(texts.get(titleKey));
    ButtonGroup group = new ButtonGroup();
    for (T value : values) {
      JRadioButtonMenuItem item = new JRadioButtonMenuItem(
        texts.get("menu.sketch.align." + value.name().toLowerCase(Locale.ROOT)), value == current);
      item.addActionListener(e -> {
        chosen.accept(value);
        showDiagram.run();
      });
      group.add(item);
      menu.add(item);
    }
    return menu;
  }
}
