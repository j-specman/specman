package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.app.tree.ProfileTreeModel;
import classman.app.tree.TreeViewState;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;
import common.input.RunnableAction;
import common.input.UiInputConventions;

import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import javax.swing.tree.DefaultMutableTreeNode;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.util.prefs.Preferences;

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

  private final ElementTree modelTree = new ElementTree(true);
  private final JTree profileTree = new ElementTree(false);
  private final DiagramViews diagramViews = new DiagramViews();
  private final ClassmanRibbon ribbon = new ClassmanRibbon(this::openFile, this::saveFile, this::undo, this::redo);
  private final RecentModelFiles recentFiles = new RecentModelFiles(Preferences.userNodeForPackage(ClassmanFrame.class));
  private final ClassmanMenuBar menuBar = new ClassmanMenuBar(recentFiles, this::openFile, this::open, this::saveFile,
    this::exit);
  private ClassmanModel_LIMO model;
  private Path modelFile;
  private final WorkingCopySession workingCopy = new WorkingCopySession(this, () -> model, this::showReloadedModel);
  private ModelTreeModel modelTreeModel;
  private ProfileTreeModel profileTreeModel;

  public ClassmanFrame() {
    setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
    JPanel content = new JPanel(new FormLayout("fill:default:grow", "pref, fill:default:grow"));
    content.add(ribbon.inScrollPane(null), CC.xy(1, 1));
    content.add(buildMainArea(), CC.xy(1, 2));
    setContentPane(content);
    setJMenuBar(menuBar);
    bindUndoKeys();
    setSize(INITIAL_WIDTH, INITIAL_HEIGHT);
    Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
    setLocation((screen.width - INITIAL_WIDTH) / 2, (screen.height - INITIAL_HEIGHT) / 2);
  }

  /** Shows the model in the trees instead of the one which was shown before.
   * @param file where the model comes from, null for a model which has no file yet */
  public void showModel(ClassmanModel_LIMO newModel, Path file) {
    installModel(newModel, file);
    expandAll(modelTree);
    expandAll(profileTree);
    diagramViews.showModel(model);
  }

  private void installModel(ClassmanModel_LIMO newModel, Path file) {
    disposeTreeModels();
    model = newModel;
    modelFile = file;
    ribbon.showCanSave(file != null);
    menuBar.showCanSave(file != null);
    model.addUndoStateListener(this::showUndoState);
    modelTreeModel = new ModelTreeModel(model);
    profileTreeModel = new ProfileTreeModel(model, AppTexts.PROFILE);
    modelTree.setModel(modelTreeModel);
    profileTree.setModel(profileTreeModel);
    installTreeActions(new ModelTreeActions(modelTree, modelTreeModel, model, new DeletionDialog(this)));
    showUndoState();
    String fileName = file == null ? AppTexts.UNTITLED : file.getFileName().toString();
    setTitle(fileName + " - " + AppTexts.PRODUCT);
  }

  /** Shows an empty model which has no file yet. */
  public void showNewModel() {
    showModel(new ClassmanModel_LIMO(AppTexts.NEW_MODEL_NAME), null);
  }

  private void installTreeActions(ModelTreeActions actions) {
    modelTree.setComponentPopupMenu(new ModelTreePopupMenu(modelTree, actions));
    InputMap keys = modelTree.getInputMap(JComponent.WHEN_FOCUSED);
    for (KeyStroke deleteKey : UiInputConventions.deleteKeyStrokes()) {
      keys.put(deleteKey, DELETE_KEY);
    }
    modelTree.getActionMap().put(DELETE_KEY, new RunnableAction(actions::deleteSelected));
  }

  private void saveFile() {
    if (canChangeModel() && modelFile != null && ModelFileSaver.save(this, model, modelFile)) {
      workingCopy.saved();
    }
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

  private void exit() {
    dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING));
  }

  private void openFile() {
    Path file = ModelFileOpener.chooseFile(this);
    if (file != null) {
      open(file);
    }
  }

  /** Shows the model of the file, or of its working copy if the user wants that, and works with the working copy from
   * now on. The user has been told if it can't be done.
   * @return true if the model is shown */
  public boolean open(Path file) {
    Path source = ModelFileOpener.chooseSource(this, file);
    if (source == null) {
      return false;
    }
    ClassmanModel_LIMO loaded = ModelFileOpener.load(this, source);
    if (loaded == null) {
      return false;
    }
    showModel(loaded, file);
    workingCopy.start(file, loaded, !source.equals(file));
    recentFiles.add(file);
    return true;
  }

  /** The working copy was changed from outside: its model replaces the one in the window, and the old history is gone. */
  private void showReloadedModel(ClassmanModel_LIMO reloaded) {
    TreeViewState modelTreeState = TreeViewState.of(modelTree);
    TreeViewState profileTreeState = TreeViewState.of(profileTree);
    installModel(reloaded, modelFile);
    modelTreeState.applyTo(modelTree);
    profileTreeState.applyTo(profileTree);
    diagramViews.reloadModel(model);
  }

  private JSplitPane buildMainArea() {
    JSplitPane trees = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(modelTree), new JScrollPane(profileTree));
    trees.setResizeWeight(0.7);
    modelTree.addMouseListener(new DiagramOpener(modelTree, diagramViews::open));
    new TreeClassDrag(modelTree, diagramViews::placeClasses);
    JSplitPane mainArea = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, trees, diagramViews);
    mainArea.setDividerLocation(TREES_WIDTH);
    return mainArea;
  }

  /** Opens every node but the classes, which stay closed so that their members don't fill the tree. */
  private static void expandAll(JTree tree) {
    for (int row = 0; row < tree.getRowCount(); row++) {
      Object node = ((DefaultMutableTreeNode) tree.getPathForRow(row).getLastPathComponent()).getUserObject();
      if (!(node instanceof Classifier_LIMO)) {
        tree.expandRow(row);
      }
    }
  }

  private void disposeTreeModels() {
    if (modelTreeModel != null) {
      modelTreeModel.dispose();
      profileTreeModel.dispose();
    }
  }
}
