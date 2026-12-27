package classman.diagram.common.editor;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import java.util.List;
import java.util.function.Consumer;

/** The menu entry for a new tagged value. With keys to offer it is a menu of them, with the way to type any other key
 * right behind them. Without it is the entry which types the tagged value whole. */
public final class TaggedValueMenuEntry {

  private TaggedValueMenuEntry() {
  }

  /** @param offered the keys the element doesn't have yet and its stereotype suggests, in the order of the stereotype
   * @param startWithKey starts to type a new tagged value which begins with the key and the equals sign
   * @param startFree starts to type a new tagged value of any key */
  public static JMenuItem of(EditorTexts texts, Can can, List<String> offered, Consumer<String> startWithKey,
                             Runnable startFree) {
    String label = texts.get("menu.class.add.taggedvalue");
    if (offered.isEmpty()) {
      return entry(label, can, startFree);
    }
    JMenu menu = new JMenu(label);
    can.applyTo(menu);
    for (String key : offered) {
      menu.add(entry(key, can, () -> startWithKey.accept(key)));
    }
    menu.add(entry(texts.get("menu.other"), can, startFree));
    return menu;
  }

  private static JMenuItem entry(String label, Can can, Runnable action) {
    JMenuItem item = new JMenuItem(label);
    can.applyTo(item);
    item.addActionListener(e -> action.run());
    return item;
  }
}
