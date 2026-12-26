package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.app.tree.ProfileTreeModel;
import classman.model.live.ClassmanModel_LIMO;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;
import common.input.RunnableAction;
import common.input.UiInputConventions;

import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.nio.file.Path;

/**
 * The main window of Classman: the ribbon bar on top, the tree of the model above the tree of the profile on the left,
 * and the area for the diagram on the right.
 */
public class ClassmanFrame extends JFrame {
  private static final String UNDO_KEY = "undo";
  private static final String REDO_KEY = "redo";
  private static final String DELETE_KEY = "deleteNode";
  private static final int INITIAL_WIDTH = 1100;
  private static final int INITIAL_HEIGHT = 700;
  private static final int TREES_WIDTH = 280;

  private final JTree modelTree = new ElementTree(true);
  private final JTree profileTree = new ElementTree(false);
  private final ClassmanRibbon ribbon = new ClassmanRibbon(this::openFile, this::undo, this::redo);
  private ClassmanModel_LIMO model;
  private ModelTreeModel modelTreeModel;
  private ProfileTreeModel profileTreeModel;

  public ClassmanFrame() {
    setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
    JPanel content = new JPanel(new FormLayout("fill:default:grow", "pref, fill:default:grow"));
    content.add(ribbon.inScrollPane(null), CC.xy(1, 1));
    content.add(buildMainArea(), CC.xy(1, 2));
    setContentPane(content);
    bindUndoKeys();
    setSize(INITIAL_WIDTH, INITIAL_HEIGHT);
    Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
    setLocation((screen.width - INITIAL_WIDTH) / 2, (screen.height - INITIAL_HEIGHT) / 2);
  }

  /** Shows the model in the trees instead of the one which was shown before.
   * @param file where the model comes from, null for a model which has no file yet */
  public void showModel(ClassmanModel_LIMO newModel, Path file) {
    disposeTreeModels();
    model = newModel;
    model.addUndoStateListener(this::showUndoState);
    modelTreeModel = new ModelTreeModel(model);
    profileTreeModel = new ProfileTreeModel(model, AppTexts.PROFILE);
    modelTree.setModel(modelTreeModel);
    profileTree.setModel(profileTreeModel);
    installTreeActions(new ModelTreeActions(modelTree, modelTreeModel, model));
    expandAll(modelTree);
    expandAll(profileTree);
    showUndoState();
    String fileName = file == null ? AppTexts.UNTITLED : file.getFileName().toString();
    setTitle(fileName + " - " + AppTexts.PRODUCT);
  }

  private void installTreeActions(ModelTreeActions actions) {
    modelTree.setComponentPopupMenu(new ModelTreePopupMenu(modelTree, actions));
    InputMap keys = modelTree.getInputMap(JComponent.WHEN_FOCUSED);
    for (KeyStroke deleteKey : UiInputConventions.deleteKeyStrokes()) {
      keys.put(deleteKey, DELETE_KEY);
    }
    modelTree.getActionMap().put(DELETE_KEY, new RunnableAction(actions::deleteSelected));
  }

  private void undo() {
    if (canChangeModel() && model.canUndo()) {
      model.undo();
    }
  }

  private void redo() {
    if (canChangeModel() && model.canRedo()) {
      model.redo();
    }
  }

  /** While a name is edited in a tree, undo and redo belong to the text and not to the model. */
  private boolean canChangeModel() {
    return model != null && !modelTree.isEditing();
  }

  private void showUndoState() {
    ribbon.showUndoState(model.canUndo(), model.canRedo());
  }

  private void bindUndoKeys() {
    InputMap keys = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
    keys.put(UiInputConventions.menuShortcut(KeyEvent.VK_Z), UNDO_KEY);
    for (KeyStroke redoKey : UiInputConventions.redoKeyStrokes()) {
      keys.put(redoKey, REDO_KEY);
    }
    getRootPane().getActionMap().put(UNDO_KEY, new RunnableAction(this::undo));
    getRootPane().getActionMap().put(REDO_KEY, new RunnableAction(this::redo));
  }

  private void openFile() {
    Path file = ModelFileOpener.chooseFile(this);
    if (file == null) {
      return;
    }
    ClassmanModel_LIMO model = ModelFileOpener.load(this, file);
    if (model != null) {
      showModel(model, file);
    }
  }

  private JSplitPane buildMainArea() {
    JSplitPane trees = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(modelTree), new JScrollPane(profileTree));
    trees.setResizeWeight(0.7);
    JSplitPane mainArea = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, trees, buildDiagramArea());
    mainArea.setDividerLocation(TREES_WIDTH);
    return mainArea;
  }

  private JPanel buildDiagramArea() {
    JPanel area = new JPanel(new FormLayout("fill:default:grow", "fill:default:grow"));
    area.add(new JLabel(AppTexts.DIAGRAM_AREA_HINT, SwingConstants.CENTER), CC.xy(1, 1));
    return area;
  }

  private static void expandAll(JTree tree) {
    for (int row = 0; row < tree.getRowCount(); row++) {
      tree.expandRow(row);
    }
  }

  private void disposeTreeModels() {
    if (modelTreeModel != null) {
      modelTreeModel.dispose();
      profileTreeModel.dispose();
    }
  }
}
