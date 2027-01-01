package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.app.tree.PackageFolding;
import classman.app.tree.ReviewCollapse;
import classman.app.tree.ProfileTreeModel;
import classman.app.tree.TreeMarks;
import classman.app.tree.TreeViewState;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.PaletteChangeColors;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Settings_LIMO;
import classman.model.live.event.ModelChange;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.ClassmanModel_V001;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;
import common.about.AboutDialog;
import common.about.ModelVersion;
import common.input.RunnableAction;
import common.input.UiInputConventions;
import common.input.WindowClosingListener;

import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;
import javax.swing.tree.DefaultMutableTreeNode;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.prefs.Preferences;

/**
 * The main window of Classman: the ribbon bar on top, the tree of the model above the tree of the profile on the left,
 * and the area for the diagram on the right.
 */
public class ClassmanFrame extends JFrame {
  private static final String UNDO_KEY = "undo";
  private static final String REDO_KEY = "redo";
  private static final String DELETE_KEY = "deleteNode";
  private static final String MOVE_UP_KEY = "moveUp";
  private static final String MOVE_DOWN_KEY = "moveDown";
  /** The names under which the look and feel of a tree has its actions for Ctrl+C and Ctrl+V. */
  private static final String COPY_KEY = "copy";
  private static final String PASTE_KEY = "paste";
  private static final int INITIAL_WIDTH = 1500;
  private static final int INITIAL_HEIGHT = 900;
  private static final int TREES_WIDTH = 380;

  private final ElementTree modelTree = new ElementTree(true);
  private final PackageFolding packageFolding = new PackageFolding(modelTree);
  private final ReviewCollapse reviewCollapse = new ReviewCollapse(modelTree);
  private final ElementTree profileTree = new ElementTree(true);
  private final DiagramViews diagramViews = new DiagramViews();
  private final FileActions fileActions = new FileActions(this::newModel, this::openFile, this::open, this::saveFile,
    this::saveFileAs, this::exit);
  private final ChangeModeActions changeActions = new ChangeModeActions(() -> this.model);
  private final WorkingCopySettings workingCopySettings = new WorkingCopySettings(Preferences.userNodeForPackage(ClassmanFrame.class));
  private final MainWindowActions windowActions = new MainWindowActions(changeActions, this::undo, this::redo,
    this::review, this::showAbout);
  private final ClassmanRibbon ribbon = new ClassmanRibbon(fileActions, changeActions, windowActions, workingCopySettings);
  private final RecentModelFiles recentFiles = new RecentModelFiles(Preferences.userNodeForPackage(ClassmanFrame.class));
  private final ClassmanMenuBar menuBar = new ClassmanMenuBar(recentFiles, fileActions, windowActions,
    this::showSettings);
  private ClassmanModel_LIMO model;
  private Path modelFile;
  private boolean hasUnsavedChanges;
  /** Set for a model which differs from its file whatever its history says, like one read from a working copy. */
  private boolean isUnsavedStateForced;
  private final WorkingCopySession workingCopy = new WorkingCopySession(this, () -> model, this::showReloadedModel,
    workingCopySettings);
  private ModelTreeModel modelTreeModel;
  private TreeMarks treeMarks;
  private ProfileTreeModel profileTreeModel;
  private ProfileTreeActions profileActions;
  private ModelTreeActions modelTreeActions;

  public ClassmanFrame() {
    setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
    addWindowListener(new WindowClosingListener(this::exit));
    JPanel content = new JPanel(new FormLayout("fill:default:grow", "pref, fill:default:grow"));
    content.add(ribbon.inScrollPane(null), CC.xy(1, 1));
    content.add(buildMainArea(), CC.xy(1, 2));
    setContentPane(content);
    setJMenuBar(menuBar);
    bindUndoKeys();
    workingCopySettings.whenChanged(workingCopy::applySettings);
    Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
    int width = Math.min(INITIAL_WIDTH, screen.width);
    int height = Math.min(INITIAL_HEIGHT, screen.height);
    setSize(width, height);
    setLocation((screen.width - width) / 2, (screen.height - height) / 2);
  }

  /** Shows the model in the trees instead of the one which was shown before.
   * @param file where the model comes from, null for a model which has no file yet */
  public void showModel(ClassmanModel_LIMO newModel, Path file) {
    installModel(newModel, file);
    isUnsavedStateForced = false;
    model.markSaved();
    hasUnsavedChanges = false;
    showTitle();
    packageFolding.showModelState();
    expandAll(profileTree);
    diagramViews.showModel(model);
  }

  private void installModel(ClassmanModel_LIMO newModel, Path file) {
    disposeTreeModels();
    model = newModel;
    modelFile = file;
    model.addUndoStateListener(this::showUndoState);
    model.addListener(this::modelChanged);
    modelTreeModel = new ModelTreeModel(model);
    profileTreeModel = new ProfileTreeModel(model, AppTexts.PROFILE);
    modelTree.setModel(modelTreeModel);
    treeMarks = new TreeMarks(model, new DiagramContentMarks(model), changeActions::changeSet, modelTree::repaint);
    modelTree.showMarks(treeMarks, new ChangePalette(new PaletteChangeColors()));
    profileTree.setModel(profileTreeModel);
    installTreeActions(new ModelTreeActions(modelTree, modelTreeModel, model, new DeletionDialog(this)));
    installProfileActions(new ProfileTreeActions(profileTree, profileTreeModel, model, new DeletionDialog(this),
      stereotype -> StereotypeDialog.choose(this, stereotype, new StereotypeNameCheck(model)),
      Toolkit.getDefaultToolkit().getSystemClipboard()));
    showUndoState();
    showChangeState();
    showTitle();
  }

  private void modelChanged(List<ModelChange> changes) {
    refreshUnsavedState();
    if (changes.stream().anyMatch(change -> change.element() instanceof Settings_LIMO)) {
      showChangeState();
    }
  }

  private void showChangeState() {
    windowActions.showChangeState();
    ribbon.showChangeState();
  }

  private void showTitle() {
    setTitle(WindowTitle.of(modelFile == null ? null : modelFile.getFileName().toString(), hasUnsavedChanges));
  }

  /** Shows a star in the title while the model is not in the state in which it was saved, which an undo can lead back
   * to. */
  private void refreshUnsavedState() {
    boolean isUnsaved = isUnsavedStateForced || !model.isAtSavedState();
    if (isUnsaved != hasUnsavedChanges) {
      hasUnsavedChanges = isUnsaved;
      showTitle();
    }
  }

  private void forceUnsavedState() {
    isUnsavedStateForced = true;
    refreshUnsavedState();
  }

  /** Shows an empty model which has no file yet. */
  public void showNewModel() {
    showModel(new ClassmanModel_LIMO(AppTexts.NEW_MODEL_NAME), null);
  }

  private void installTreeActions(ModelTreeActions actions) {
    modelTreeActions = actions;
    actions.whenDiagramCreated(diagramViews::open);
    modelTree.setComponentPopupMenu(new ModelTreePopupMenu(modelTree, actions,
      new ShowInDiagramMenu(new WhereUsed(model), diagramViews::show), diagramViews::open));
    InputMap keys = modelTree.getInputMap(JComponent.WHEN_FOCUSED);
    for (KeyStroke deleteKey : UiInputConventions.deleteKeyStrokes()) {
      keys.put(deleteKey, DELETE_KEY);
    }
    modelTree.getActionMap().put(DELETE_KEY, new RunnableAction(actions::deleteSelected));
    ModelTreeTransfer.install(modelTree, actions);
    keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.ALT_DOWN_MASK), MOVE_UP_KEY);
    keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.ALT_DOWN_MASK), MOVE_DOWN_KEY);
    modelTree.getActionMap().put(MOVE_UP_KEY, new RunnableAction(() -> actions.moveSelected(-1)));
    modelTree.getActionMap().put(MOVE_DOWN_KEY, new RunnableAction(() -> actions.moveSelected(1)));
  }

  private void installProfileActions(ProfileTreeActions actions) {
    profileActions = actions;
    profileTree.setNameCheck(new ProfileNameCheck(model), this::showNameProblem);
    ProfileTreeTransfer.install(profileTree, actions, new ProfileMove(model), this::showNameProblem);
    profileTree.setComponentPopupMenu(new ProfileTreePopupMenu(profileTree, actions,
      new ShowInDiagramMenu(new WhereUsed(model), diagramViews::show)));
    InputMap keys = profileTree.getInputMap(JComponent.WHEN_FOCUSED);
    for (KeyStroke deleteKey : UiInputConventions.deleteKeyStrokes()) {
      keys.put(deleteKey, DELETE_KEY);
    }
    profileTree.getActionMap().put(DELETE_KEY, new RunnableAction(actions::deleteSelected));
    profileTree.getActionMap().put(COPY_KEY, new RunnableAction(actions::copySelected));
    profileTree.getActionMap().put(PASTE_KEY, new RunnableAction(actions::paste));
  }

  private void showNameProblem(String problem) {
    JOptionPane.showMessageDialog(this, problem, AppTexts.NAME_REFUSED, JOptionPane.WARNING_MESSAGE);
  }

  /** Writes the model to its file, or asks where to write it if it has none yet.
   * @return true if the model has been written */
  private boolean saveFile() {
    if (!canChangeModel()) {
      return false;
    }
    if (modelFile == null) {
      return saveFileAs();
    }
    if (!ModelFileSaver.save(this, model, modelFile)) {
      return false;
    }
    workingCopy.saved();
    markSaved();
    return true;
  }

  /** Asks where to write the model, and writes it there. The model has that file from then on.
   * @return true if the model has been written */
  private boolean saveFileAs() {
    if (!canChangeModel()) {
      return false;
    }
    Path file = ModelFileSaver.chooseFile(this, modelFile);
    if (file == null || !ModelFileSaver.save(this, model, file)) {
      return false;
    }
    modelFile = file;
    workingCopy.start(file, model, false);
    recentFiles.add(file);
    markSaved();
    return true;
  }

  private void markSaved() {
    isUnsavedStateForced = false;
    model.markSaved();
    hasUnsavedChanges = false;
    showTitle();
  }

  /** Starts an empty model, after the user has decided what to do with the changes of the one which is open. */
  private void newModel() {
    if (canLeaveModel()) {
      workingCopy.stop();
      showNewModel();
    }
  }

  /** @return true if the model which is open can be left: it has no changes which are not saved, or the user has saved
   * them or doesn't want them. False if the user gave up or the model couldn't be saved. */
  private boolean canLeaveModel() {
    if (model == null || !hasUnsavedChanges) {
      return true;
    }
    String name = modelFile == null ? AppTexts.UNTITLED : modelFile.getFileName().toString();
    return switch (SaveChangesPrompt.ask(this, name)) {
      case SAVE -> saveFile();
      case DISCARD -> true;
      case CANCEL -> false;
    };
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
    windowActions.showUndoState(model.canUndo(), model.canRedo());
  }

  private void review() {
    if (treeMarks != null) {
      reviewCollapse.collapseUnmarked(treeMarks);
    }
  }

  private void showAbout() {
    AboutDialog.show(this, AppTexts.ABOUT, AppTexts.PRODUCT,
      AppTexts.MODEL_VERSION + " " + ModelVersion.of(ClassmanModel_V001.class));
  }

  private void showSettings() {
    SettingsDialog.show(this, workingCopySettings, new AppLanguage(Preferences.userNodeForPackage(ClassmanFrame.class)));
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
    if (canLeaveModel()) {
      workingCopy.stop();
      System.exit(0);
    }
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
    if (!canLeaveModel()) {
      return false;
    }
    workingCopy.discardForReopening(file);
    Path source = ModelFileOpener.chooseSource(this, file);
    if (source == null) {
      return false;
    }
    ClassmanModel_LIMO loaded = ModelFileOpener.load(this, source);
    if (loaded == null) {
      return false;
    }
    showModel(loaded, file);
    boolean isWorkingCopyUsed = !source.equals(file);
    workingCopy.start(file, loaded, isWorkingCopyUsed);
    if (isWorkingCopyUsed) {
      forceUnsavedState();
    }
    recentFiles.add(file);
    return true;
  }

  /** Shows the diagram with the ID, in the tab or the window it is in if it is open already.
   * @return false if the model has no such diagram */
  public boolean openDiagram(String diagramId) {
    Optional<Diagram_LIMO> diagram = model.diagrams().stream().filter(each -> each.id().equals(diagramId)).findFirst();
    diagram.ifPresent(diagramViews::open);
    return diagram.isPresent();
  }

  /** Shows the element with the ID in the tree of the model, which the user asked for in a diagram, and brings the main
   * window to the front, which may be behind a window of a diagram. */
  private void showInModelTree(String elementId) {
    AbstractElement_LIMO element = model.find(elementId);
    if (element instanceof Stereotype_LIMO stereotype) {
      profileActions.show(stereotype);
      toFront();
    }
    else if (element != null) {
      modelTreeActions.show(element);
      toFront();
    }
  }

  /** The working copy was changed from outside: its model replaces the one in the window, and the old history is gone. */
  private void showReloadedModel(ClassmanModel_LIMO reloaded) {
    TreeViewState modelTreeState = TreeViewState.of(modelTree);
    TreeViewState profileTreeState = TreeViewState.of(profileTree);
    isUnsavedStateForced = true;
    hasUnsavedChanges = true;
    installModel(reloaded, modelFile);
    modelTreeState.applyTo(modelTree);
    packageFolding.rememberView();
    profileTreeState.applyTo(profileTree);
    diagramViews.reloadModel(model);
  }

  /** Puts what the user has dragged out of the tree and dropped outside of it into the diagram under the mouse: classes
   * as boxes or lifelines, diagrams as links. A mixture of both, or a package, is not put anywhere. */
  private void placeNodesInDiagram(List<AbstractNode_LIMO> nodes, Point screenPoint) {
    List<Classifier_LIMO> classes = new ArrayList<>();
    List<Diagram_LIMO> diagrams = new ArrayList<>();
    for (AbstractNode_LIMO node : nodes) {
      if (node instanceof Classifier_LIMO classifier) {
        classes.add(classifier);
      }
      else if (node instanceof Diagram_LIMO diagram) {
        diagrams.add(diagram);
      }
      else {
        return;
      }
    }
    if (diagrams.isEmpty()) {
      diagramViews.placeClasses(classes, screenPoint);
    }
    else if (classes.isEmpty()) {
      diagramViews.placeDiagrams(diagrams, screenPoint);
    }
  }

  private JSplitPane buildMainArea() {
    JSplitPane trees = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(modelTree), new JScrollPane(profileTree));
    trees.setResizeWeight(0.7);
    modelTree.addMouseListener(new DoubleClickOpener<>(modelTree, Diagram_LIMO.class, diagramViews::open,
      modelTree::isOnIconAt));
    ReturnKeyOpener.install(modelTree, Diagram_LIMO.class, diagramViews::open);
    profileTree.addMouseListener(new DoubleClickOpener<>(profileTree, Stereotype_LIMO.class,
      stereotype -> profileActions.edit(stereotype)));
    ReturnKeyOpener.install(profileTree, Stereotype_LIMO.class, stereotype -> profileActions.edit(stereotype));
    profileTree.addMouseListener(new DoubleClickOpener<>(profileTree, ProfilePackage_LIMO.class,
      profilePackage -> profileActions.renameSelected()));
    new TreeNodeDrag(modelTree, () -> modelTreeActions, this::placeNodesInDiagram);
    new RelationDrag(modelTree, diagramViews::placeRelation);
    diagramViews.whenShowingInModel(this::showInModelTree);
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
      treeMarks.dispose();
      profileTreeModel.dispose();
    }
  }
}
