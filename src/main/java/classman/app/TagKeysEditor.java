package classman.app;

import classman.diagram.common.model.v001.change.TaggedValueFormat_V001;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.util.ArrayList;
import java.util.List;

/**
 * The tag keys of a stereotype as a list: the user types a key and adds it, removes the selected one, and moves it up and
 * down, because the order is the one in which the editors offer them. A key is a name as the diagram format has them, so
 * "OWNER    bla" is no key, and none is in the list twice. What is typed into the field and is a key which could be added
 * counts as well, so that a key which the user typed and forgot to add is not lost.
 */
class TagKeysEditor extends JPanel {
  private static final int VISIBLE_ROWS = 4;
  private static final int FIELD_COLUMNS = 14;

  private final DefaultListModel<String> keys = new DefaultListModel<>();
  private final JList<String> list = new JList<>(keys);
  private final JTextField field = new JTextField(FIELD_COLUMNS);
  private final JButton addButton = new JButton(AppTexts.TAG_KEY_ADD);
  private final JButton removeButton = new JButton(AppTexts.TAG_KEY_REMOVE);
  private final JButton upButton = new JButton(AppTexts.TAG_KEY_UP);
  private final JButton downButton = new JButton(AppTexts.TAG_KEY_DOWN);
  private final List<Runnable> changeListeners = new ArrayList<>();

  TagKeysEditor(List<String> start) {
    super(new FormLayout("fill:pref:grow, 6px, pref", "pref, 6px, pref, 4px, pref, 4px, pref, 4px, pref"));
    start.forEach(keys::addElement);
    list.setVisibleRowCount(VISIBLE_ROWS);
    list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    add(new JScrollPane(list), CC.xywh(1, 3, 1, 7));
    add(field, CC.xy(1, 1));
    add(addButton, CC.xy(3, 1));
    add(removeButton, CC.xy(3, 3));
    add(upButton, CC.xy(3, 5));
    add(downButton, CC.xy(3, 7));
    addButton.addActionListener(e -> addTyped());
    field.addActionListener(e -> addTyped());
    removeButton.addActionListener(e -> removeSelected());
    upButton.addActionListener(e -> moveSelected(-1));
    downButton.addActionListener(e -> moveSelected(1));
    list.addListSelectionListener(e -> showButtons());
    field.getDocument().addDocumentListener(new DocumentListener() {
      @Override
      public void insertUpdate(DocumentEvent e) {
        changed();
      }

      @Override
      public void removeUpdate(DocumentEvent e) {
        changed();
      }

      @Override
      public void changedUpdate(DocumentEvent e) {
        changed();
      }
    });
    showButtons();
  }

  JTextField keyField() {
    return field;
  }

  JList<String> keyList() {
    return list;
  }

  /** @return the keys in their order, and the one which is typed and could be added, at the end */
  List<String> keys() {
    List<String> all = new ArrayList<>();
    for (int i = 0; i < keys.size(); i++) {
      all.add(keys.get(i));
    }
    if (typed().isEmpty() || problem() != null) {
      return all;
    }
    all.add(typed());
    return all;
  }

  /** @return what is wrong with the key which is typed, null if nothing is or nothing is typed */
  String problem() {
    String key = typed();
    if (key.isEmpty()) {
      return null;
    }
    if (!TaggedValueFormat_V001.isValidKey(key)) {
      return AppTexts.tagKeyInvalid(key);
    }
    return keys.contains(key) ? AppTexts.tagKeyTaken(key) : null;
  }

  /** @param listener is told when the keys or the typed text change */
  void whenChanged(Runnable listener) {
    changeListeners.add(listener);
  }

  /** Takes all keys away, the typed one too. */
  void clear() {
    keys.clear();
    field.setText("");
    changed();
  }

  @Override
  public void setEnabled(boolean enabled) {
    super.setEnabled(enabled);
    field.setEnabled(enabled);
    list.setEnabled(enabled);
    showButtons();
  }

  /** Puts the typed key at the end of the list, if it is one which could be added. */
  void addTyped() {
    if (typed().isEmpty() || problem() != null) {
      return;
    }
    keys.addElement(typed());
    select(keys.size() - 1);
    field.setText("");
    changed();
  }

  void removeSelected() {
    int index = list.getSelectedIndex();
    if (index < 0) {
      return;
    }
    keys.remove(index);
    if (!keys.isEmpty()) {
      select(Math.min(index, keys.size() - 1));
    }
    changed();
  }

  /** @param distance -1 to move the selected key up, 1 to move it down */
  void moveSelected(int distance) {
    int index = list.getSelectedIndex();
    int target = index + distance;
    if (index < 0 || target < 0 || target >= keys.size()) {
      return;
    }
    String key = keys.remove(index);
    keys.add(target, key);
    select(target);
    changed();
  }

  /** Selects the key and scrolls the list so that it is in view. */
  private void select(int index) {
    list.setSelectedIndex(index);
    list.ensureIndexIsVisible(index);
  }

  private String typed() {
    return field.getText().strip();
  }

  private void changed() {
    showButtons();
    changeListeners.forEach(Runnable::run);
  }

  private void showButtons() {
    int index = list.getSelectedIndex();
    boolean editable = isEnabled();
    addButton.setEnabled(editable && !typed().isEmpty() && problem() == null);
    removeButton.setEnabled(editable && index >= 0);
    upButton.setEnabled(editable && index > 0);
    downButton.setEnabled(editable && index >= 0 && index < keys.size() - 1);
  }
}
