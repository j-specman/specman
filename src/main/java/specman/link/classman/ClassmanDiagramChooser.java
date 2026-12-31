package specman.link.classman;

import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;
import specman.i18n.ICheckBox;
import specman.link.AliasPanelSelection;

import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static specman.i18n.Messages.i18n;

/** The row of the dialog to link a diagram of a model file in which the user chooses the diagram. Nothing is chosen to
 * start with: a first entry would be an arbitrary choice. The list can be sorted alphabetically and narrowed to one kind
 * of diagram and to the names which contain a text, because a model can have hundreds of diagrams. It has a scroll bar if
 * the entries don't fit. */
public class ClassmanDiagramChooser extends JPanel implements AliasPanelSelection {
  @Serial
  private static final long serialVersionUID = 1L;

  public static final String KIND_BOX = "diagram.kind";
  public static final String TEXT_FIELD = "diagram.text";
  public static final String SORT_BOX = "diagram.sort";
  public static final String LIST = "diagram.list";

  private static final int VISIBLE_ROWS = 8;
  private static final int ACTIVATING_CLICKS = 2;
  private static final int TEXT_FIELD_COLUMNS = 16;
  private static final String LONGEST_NAME_EXAMPLE = "MMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMM";

  private final List<ClassmanDiagramEntry> entries;
  /** The keywords of the kinds the combo box offers after "all kinds", which stands for null. */
  private final List<String> kindKeywords = new ArrayList<>();
  private final JComboBox<String> kindBox = new JComboBox<>();
  private final JTextField textField = new JTextField(TEXT_FIELD_COLUMNS);
  private final ICheckBox sortBox = new ICheckBox("dialog.classman.diagram.sort");
  private final DefaultListModel<ClassmanDiagramEntry> listModel = new DefaultListModel<>();
  private final JList<ClassmanDiagramEntry> list = new JList<>(listModel);
  private final List<Runnable> changeListeners = new ArrayList<>();
  private final List<Runnable> activationListeners = new ArrayList<>();
  private boolean isRefreshing;

  public ClassmanDiagramChooser(List<ClassmanDiagramEntry> entries) {
    super(new FormLayout("default, 6px, fill:default:grow, 6px, default", "pref, 4px, fill:pref"));
    this.entries = List.copyOf(entries);
    fillKindBox();
    kindBox.setName(KIND_BOX);
    textField.setName(TEXT_FIELD);
    textField.putClientProperty("JTextField.placeholderText", i18n("dialog.classman.diagram.filter.placeholder"));
    sortBox.setName(SORT_BOX);
    list.setName(LIST);
    list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    list.setCellRenderer(new ClassmanDiagramRenderer());
    list.setPrototypeCellValue(new ClassmanDiagramEntry("00000000", SEQUENCE_KIND, LONGEST_NAME_EXAMPLE));
    list.setVisibleRowCount(VISIBLE_ROWS);
    list.setToolTipText("");
    JScrollPane scrollPane = new JScrollPane(list, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
      ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    add(kindBox, CC.xy(1, 1));
    add(textField, CC.xy(3, 1));
    add(sortBox, CC.xy(5, 1));
    add(scrollPane, CC.xyw(1, 3, 5));
    kindBox.addActionListener(event -> refreshList());
    sortBox.addActionListener(event -> refreshList());
    textField.getDocument().addDocumentListener(new DocumentListener() {
      @Override public void insertUpdate(DocumentEvent e) { refreshList(); }
      @Override public void removeUpdate(DocumentEvent e) { refreshList(); }
      @Override public void changedUpdate(DocumentEvent e) { refreshList(); }
    });
    list.addListSelectionListener(event -> {
      if (!event.getValueIsAdjusting() && !isRefreshing) {
        changeListeners.forEach(Runnable::run);
      }
    });
    list.addMouseListener(new MouseAdapter() {
      @Override
      public void mouseClicked(MouseEvent event) {
        int index = list.locationToIndex(event.getPoint());
        Rectangle cell = index < 0 ? null : list.getCellBounds(index, index);
        if (event.getClickCount() == ACTIVATING_CLICKS && cell != null && cell.contains(event.getPoint())) {
          activationListeners.forEach(Runnable::run);
        }
      }
    });
    refreshList();
  }

  /** The kinds which the model has, in the order the user knows them. */
  private void fillKindBox() {
    kindBox.addItem(i18n("dialog.classman.diagram.kind.all"));
    for (String keyword : List.of(CLASS_KIND, SEQUENCE_KIND, SKETCH_KIND)) {
      if (entries.stream().anyMatch(entry -> entry.kind().equals(keyword))) {
        kindKeywords.add(keyword);
        kindBox.addItem(ClassmanDiagramEntry.kindText(keyword));
      }
    }
  }

  private String chosenKind() {
    int index = kindBox.getSelectedIndex();
    return index <= 0 ? null : kindKeywords.get(index - 1);
  }

  /** Shows the entries which pass the filter. The choice stays if the entry is still shown, otherwise it is gone. */
  private void refreshList() {
    ClassmanDiagramEntry before = selected();
    isRefreshing = true;
    listModel.clear();
    listModel.addAll(ClassmanDiagramFilter.apply(entries, chosenKind(), textField.getText(), sortBox.isSelected()));
    if (before != null && listModel.contains(before)) {
      list.setSelectedValue(before, true);
    }
    isRefreshing = false;
    if (before != selected()) {
      changeListeners.forEach(Runnable::run);
    }
  }

  /** @return the diagram the user chose, null if there is none */
  public ClassmanDiagramEntry selected() {
    return list.getSelectedValue();
  }

  @Override
  public JComponent component() {
    return this;
  }

  @Override
  public String labelKey() {
    return "dialog.classman.alias.diagram.label";
  }

  @Override
  public JComponent focusTarget() {
    return textField;
  }

  @Override
  public boolean isComplete() {
    return selected() != null;
  }

  @Override
  public void onChange(Runnable listener) {
    changeListeners.add(listener);
  }

  @Override
  public void onActivate(Runnable listener) {
    activationListeners.add(listener);
  }
}
