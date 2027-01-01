package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.editor.EditorViewPort;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.kind.DiagramKinds;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelChangeType;
import classman.model.live.event.ModelListener;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The area of the main window which shows the open diagrams. It shows a hint while there is none, and tabs as soon as
 * there is one, so that the name of the diagram is always to be seen and even the only one can be closed. A diagram can
 * be opened in a window of its own from its tab, and be put back from
 * there. A diagram which is removed from the model is closed, one which is renamed or changed is shown anew.
 */
class DiagramViews extends JPanel implements ModelListener {
  private DiagramKinds kinds;
  private ProfileStereotypes profile;
  /** All open diagrams, in the order in which they were opened, the ones in own windows among them. */
  private final List<DiagramView> views = new ArrayList<>();
  private final Map<DiagramView, DetachedDiagramWindow> windows = new HashMap<>();
  private final JTabbedPane tabs = new JTabbedPane();
  private final JLabel hint = new JLabel(AppTexts.DIAGRAM_AREA_HINT, SwingConstants.CENTER);
  private ClassmanModel_LIMO model;
  private Consumer<String> showingInModel = id -> { };

  DiagramViews() {
    super(new FormLayout("fill:0px:grow", "fill:0px:grow"));
    arrange(null);
  }

  /** @param show shows the element with the ID in the explorer of the model, when the user asks for it in a diagram */
  void whenShowingInModel(Consumer<String> show) {
    showingInModel = show;
  }

  /** Shows the diagrams of the model instead of those of the one which was shown before: no diagram is open. */
  void showModel(ClassmanModel_LIMO newModel) {
    for (DetachedDiagramWindow window : windows.values()) {
      window.dispose();
    }
    windows.clear();
    views.forEach(DiagramView::dispose);
    views.clear();
    useModel(newModel);
    arrange(null);
  }

  /**
   * Shows the model which has been read from the same file again instead of the one before, which is what an agent
   * does when it changes the working copy. The open diagrams stay open where they are, with their zoom and scroll
   * position, and show what the new model says. One which the new model doesn't have any more is closed. What was being
   * done in an editor is dropped.
   */
  void reloadModel(ClassmanModel_LIMO newModel) {
    String shownId = idOf(shownView());
    List<String> titlesBefore = views.stream().map(DiagramView::title).toList();
    useModel(newModel);
    boolean isArrangementOutdated = false;
    for (DiagramView view : List.copyOf(views)) {
      Diagram_LIMO diagram = diagramWithId(view.diagram().id());
      if (diagram == null) {
        close(view);
      }
      else if (!canKeep(view, diagram)) {
        replace(view, diagram);
        isArrangementOutdated = true;
      }
    }
    if (isArrangementOutdated || !titlesBefore.equals(views.stream().map(DiagramView::title).toList())) {
      showNames();
      arrange(shownId == null ? null : viewOf(diagramWithId(shownId)));
    }
  }

  /** @return the diagram of the model with the ID, null if there is none */
  private Diagram_LIMO diagramWithId(String id) {
    return model.find(id) instanceof Diagram_LIMO diagram ? diagram : null;
  }

  private void useModel(ClassmanModel_LIMO newModel) {
    if (model != null) {
      model.removeListener(this);
    }
    model = newModel;
    if (profile == null) {
      profile = new ProfileStereotypes(newModel);
      kinds = new DiagramKinds(new StandaloneClassmanServices(profile));
    }
    else {
      profile.useModel(newModel);
    }
    model.addListener(this);
  }

  /** @return whether the view shows the diagram of the new model, after it has been told to: a picture of a diagram
   * needs an editor as soon as the source can be edited, and an editor which refuses the source needs to be a picture */
  private boolean canKeep(DiagramView view, Diagram_LIMO diagram) {
    boolean isSameKind = diagram.kind().equals(view.diagram().kind());
    boolean isPictureStaying = view instanceof EditorDiagramView || !isEditable(diagram);
    return isSameKind && isPictureStaying && view.rebind(model, diagram);
  }

  private boolean isEditable(Diagram_LIMO diagram) {
    try {
      if (diagram.kind().equals(kinds.classDiagram.keyword())) {
        new ClassDiagramParser_V001().parse(diagram.source.get());
        return true;
      }
      if (diagram.kind().equals(kinds.sequenceDiagram.keyword())) {
        new SequenceDiagramParser_V001().parse(diagram.source.get());
        return true;
      }
      if (diagram.kind().equals(kinds.sketchDiagram.keyword())) {
        new SketchDiagramParser_V001().parse(diagram.source.get());
        return true;
      }
      return false;
    }
    catch (ClassDiagramParseException | SequenceDiagramParseException | SketchDiagramParseException refused) {
      return false;
    }
  }

  /** Puts a new view of the diagram where the view was, in the same window and with the same zoom if it had one. */
  private void replace(DiagramView view, Diagram_LIMO diagram) {
    DiagramView fresh = createView(diagram);
    EditorViewPort viewPort = view.viewPort();
    if (viewPort != null) {
      fresh.showViewPort(viewPort);
    }
    DetachedDiagramWindow window = windows.remove(view);
    Rectangle bounds = window == null ? null : window.getBounds();
    views.set(views.indexOf(view), fresh);
    view.dispose();
    if (window != null) {
      window.dispose();
      detach(fresh, bounds);
    }
  }

  private static String idOf(DiagramView view) {
    return view == null ? null : view.diagram().id();
  }

  /** Shows the diagram, in the tab or the window it is in already if it is open. */
  void open(Diagram_LIMO diagram) {
    DiagramView view = viewOf(diagram);
    if (view == null) {
      view = createView(diagram);
      views.add(view);
    }
    if (isDetached(view)) {
      windows.get(view).toFront();
    }
    else {
      arrange(view);
    }
  }

  /** Shows the diagram like {@link #open}, and selects the element in it, with the visible part of the diagram moved
   * to it if it has to be. For a stereotype that is the elements which have it, together. A diagram which has no editor
   * is only shown. */
  void show(Diagram_LIMO diagram, AbstractElement_LIMO element) {
    open(diagram);
    DiagramView view = viewOf(diagram);
    if (element instanceof Stereotype_LIMO stereotype) {
      view.showUsersOf(stereotype);
    }
    else {
      view.showElement(element);
    }
  }

  /** Puts the classes into the diagram which shows the point on the screen, at that point, and selects them there. A
   * class diagram shows them as boxes, a sequence diagram as lifelines. Nothing happens if the point is on no diagram
   * which can take them. */
  void placeClasses(List<Classifier_LIMO> classes, Point screenPoint) {
    for (DiagramView view : views) {
      if (view.dropClasses(classes, screenPoint)) {
        return;
      }
    }
  }

  /** Puts a link to each of the diagrams into the diagram which shows the point on the screen, at that point, and
   * selects it there. Nothing happens if the point is on no diagram which can hold links. */
  void placeDiagrams(List<Diagram_LIMO> diagrams, Point screenPoint) {
    for (DiagramView view : views) {
      if (view.dropDiagrams(diagrams, screenPoint)) {
        return;
      }
    }
  }

  /** Puts the relation, with the classes at its ends which the diagram lacks, into the class diagram which shows the
   * point on the screen. Nothing happens if the point is on no diagram which can take it. */
  void placeRelation(Relation_LIMO relation, Point screenPoint) {
    for (DiagramView view : views) {
      if (view.dropRelation(relation, screenPoint)) {
        return;
      }
    }
  }

  /** @return the ID of the diagram which the main window shows, null if it shows none */
  String shownDiagramId() {
    return idOf(shownView());
  }

  /** @return the view of the selected tab, null if the main window shows none */
  private DiagramView shownView() {
    return selectedView();
  }

  /** Every form of diagram gets its editor, which can open the diagrams its links lead to. */
  private DiagramView createView(Diagram_LIMO diagram) {
    DiagramView view = createViewOfKind(diagram);
    if (view instanceof EditorDiagramView<?> editorView) {
      editorView.host().whenOpeningDiagram(this::openDiagramWithId);
    }
    return view;
  }

  /** Shows the diagram with the ID, in the tab or the window it is in if it is open already. Nothing happens if the
   * model has no such diagram. */
  private void openDiagramWithId(String diagramId) {
    Diagram_LIMO diagram = model.find(diagramId, Diagram_LIMO.class);
    if (diagram != null) {
      open(diagram);
    }
  }

  /** A source which the editor refuses is shown as a picture, which says what is wrong with such a source. */
  private DiagramView createViewOfKind(Diagram_LIMO diagram) {
    try {
      if (diagram.kind().equals(kinds.classDiagram.keyword())) {
        return ClassDiagramEditorView.create(model, diagram, kinds, profile, id -> showingInModel.accept(id));
      }
      if (diagram.kind().equals(kinds.sequenceDiagram.keyword())) {
        return SequenceDiagramEditorView.create(model, diagram, kinds, profile, id -> showingInModel.accept(id));
      }
      if (diagram.kind().equals(kinds.sketchDiagram.keyword())) {
        return SketchDiagramEditorView.create(model, diagram, kinds, profile, id -> showingInModel.accept(id));
      }
    }
    catch (ClassDiagramParseException | SequenceDiagramParseException | SketchDiagramParseException
           | IllegalArgumentException refused) {
      return new PictureDiagramView(diagram, kinds);
    }
    return new PictureDiagramView(diagram, kinds);
  }

  int openCount() {
    return views.size();
  }

  boolean isShowingTabs() {
    return tabs.getParent() == this;
  }

  boolean isDetached(DiagramView view) {
    return windows.containsKey(view);
  }

  void close(DiagramView view) {
    DiagramView shown = isDetached(view) ? selectedView() : dockedNeighborOf(view);
    views.remove(view);
    view.dispose();
    DetachedDiagramWindow window = windows.remove(view);
    if (window != null) {
      window.dispose();
    }
    arrange(shown);
  }

  /** Puts the diagram into a window of its own and shows the other diagrams of the tabs. */
  void detach(DiagramView view) {
    detach(view, null);
  }

  /** @param bounds where the window is put, null for the place which a new window gets */
  private void detach(DiagramView view, Rectangle bounds) {
    DiagramView neighbor = dockedNeighborOf(view);
    DetachedDiagramWindow window = new DetachedDiagramWindow(view, this, () -> dock(view), () -> close(view));
    if (bounds != null) {
      window.setBounds(bounds);
    }
    windows.put(view, window);
    arrange(neighbor);
    window.setVisible(true);
  }

  /** Puts the diagram of a window of its own back into the tabs, and shows it there. */
  void dock(DiagramView view) {
    DetachedDiagramWindow window = windows.remove(view);
    if (window != null) {
      window.dispose();
    }
    arrange(view);
  }

  @Override
  public void modelChanged(List<ModelChange> changes) {
    boolean isArrangementOutdated = false;
    for (ModelChange change : changes) {
      isArrangementOutdated |= apply(change);
    }
    if (isArrangementOutdated) {
      closeRemovedDiagrams();
      showNames();
      arrange(selectedView());
    }
  }

  /** @return true if the way the views are arranged has to be made anew */
  private boolean apply(ModelChange change) {
    if (change.type() == ModelChangeType.REMOVED) {
      return true;
    }
    if (change.type() != ModelChangeType.CHANGED || !(change.element() instanceof Diagram_LIMO diagram)) {
      return false;
    }
    DiagramView view = viewOf(diagram);
    if (view == null) {
      return false;
    }
    if (change.property() == diagram.source) {
      view.refresh();
    }
    return change.property() == diagram.name;
  }

  private void closeRemovedDiagrams() {
    for (DiagramView view : List.copyOf(views)) {
      if (model.find(view.diagram().id()) == null) {
        close(view);
      }
    }
  }

  private void showNames() {
    for (Map.Entry<DiagramView, DetachedDiagramWindow> entry : windows.entrySet()) {
      entry.getValue().showTitle(entry.getKey().title());
    }
  }

  DiagramView viewOf(Diagram_LIMO diagram) {
    for (DiagramView view : views) {
      if (view.diagram() == diagram) {
        return view;
      }
    }
    return null;
  }

  /** @return the views which are in the main window, in the order of their tabs */
  private List<DiagramView> dockedViews() {
    List<DiagramView> docked = new ArrayList<>();
    for (DiagramView view : views) {
      if (!isDetached(view)) {
        docked.add(view);
      }
    }
    return docked;
  }

  /** @return the view of the main window which takes the place of the view when it leaves, null if there is none */
  private DiagramView dockedNeighborOf(DiagramView view) {
    List<DiagramView> docked = dockedViews();
    int index = docked.indexOf(view);
    docked.remove(view);
    return docked.isEmpty() ? null : docked.get(Math.min(Math.max(index, 0), docked.size() - 1));
  }

  /** @return the view whose tab is selected, null if there are no tabs */
  private DiagramView selectedView() {
    Component selected = tabs.getSelectedComponent();
    return selected instanceof DiagramView view && views.contains(view) && !isDetached(view) ? view : null;
  }

  /** Puts the views of the main window where they belong for their number. The tabs are made anew, so that they carry
   * the current names.
   * @param selected the view to show if there are tabs, null for the first one */
  private void arrange(DiagramView selected) {
    List<DiagramView> docked = dockedViews();
    removeAll();
    tabs.removeAll();
    if (docked.isEmpty()) {
      add(hint, CC.xy(1, 1));
    }
    else {
      fillTabs(docked, selected);
      add(tabs, CC.xy(1, 1));
    }
    revalidate();
    repaint();
  }

  private void fillTabs(List<DiagramView> docked, DiagramView selected) {
    for (DiagramView view : docked) {
      tabs.addTab(view.title(), view);
      tabs.setTabComponentAt(tabs.getTabCount() - 1,
        new DiagramTab(view.title(), () -> detach(view), () -> close(view)));
    }
    if (selected != null && docked.contains(selected)) {
      tabs.setSelectedComponent(selected);
    }
  }
}
