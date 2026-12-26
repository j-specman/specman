package classman.app;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The area of the main window which shows the open diagrams. It shows a hint while there is none, the diagram itself
 * while there is one, and tabs as soon as there are two, so that the window stays quiet for the user who works with one
 * diagram, which is the usual case. A diagram can be opened in a window of its own from its tab, and be put back from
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

  DiagramViews() {
    super(new FormLayout("fill:0px:grow", "fill:0px:grow"));
    arrange(null);
  }

  /** Shows the diagrams of the model instead of those of the one which was shown before: no diagram is open. */
  void showModel(ClassmanModel_LIMO newModel) {
    if (model != null) {
      model.removeListener(this);
    }
    for (DetachedDiagramWindow window : windows.values()) {
      window.dispose();
    }
    windows.clear();
    views.forEach(DiagramView::dispose);
    views.clear();
    model = newModel;
    profile = new ProfileStereotypes(newModel);
    kinds = new DiagramKinds(new StandaloneClassmanServices(profile));
    model.addListener(this);
    arrange(null);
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

  /** A class diagram gets its editor. A source which the editor refuses, and the other forms of diagram, are shown as a
   * picture, which says what is wrong with such a source. */
  private DiagramView createView(Diagram_LIMO diagram) {
    if (diagram.kind().equals(kinds.classDiagram.keyword())) {
      try {
        return new ClassDiagramEditorView(model, diagram, kinds, profile);
      }
      catch (ClassDiagramParseException | IllegalArgumentException refused) {
        return new PictureDiagramView(diagram, kinds);
      }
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
    DiagramView neighbor = dockedNeighborOf(view);
    DetachedDiagramWindow window = new DetachedDiagramWindow(view, this, () -> dock(view), () -> close(view));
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
    else if (docked.size() == 1) {
      add(docked.get(0), CC.xy(1, 1));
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
