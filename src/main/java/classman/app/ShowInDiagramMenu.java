package classman.app;

import classman.app.tree.TreeIcons;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Diagram_LIMO;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The entry of the context menu of the model tree which leads from an element to the diagrams where it appears, see
 * {@link WhereUsed}: a plain entry if there is one diagram, a menu of the diagrams if there are several, and a disabled
 * entry if there is none. Each diagram has the icon of its kind in front of its name, like in the tree.
 */
class ShowInDiagramMenu {
  private final WhereUsed whereUsed;
  private final BiConsumer<Diagram_LIMO, AbstractElement_LIMO> show;

  /** @param show opens the diagram, or brings it to the front, and shows the element in it */
  ShowInDiagramMenu(WhereUsed whereUsed, BiConsumer<Diagram_LIMO, AbstractElement_LIMO> show) {
    this.whereUsed = whereUsed;
    this.show = show;
  }

  /** @param selected what is selected in the tree, which may be something which is not an element of the model */
  JMenuItem entryFor(Object selected) {
    List<Diagram_LIMO> diagrams = selected instanceof AbstractElement_LIMO element ? whereUsed.diagramsOf(element) : List.of();
    if (diagrams.isEmpty()) {
      JMenuItem none = new JMenuItem(AppTexts.SHOW_IN_DIAGRAM);
      none.setEnabled(false);
      return none;
    }
    AbstractElement_LIMO element = (AbstractElement_LIMO) selected;
    if (diagrams.size() == 1) {
      return itemFor(AppTexts.showInDiagram(diagrams.get(0).name.get()), diagrams.get(0), element);
    }
    JMenu menu = new JMenu(AppTexts.SHOW_IN_DIAGRAM);
    for (Diagram_LIMO diagram : diagrams) {
      menu.add(itemFor(diagram.name.get(), diagram, element));
    }
    return menu;
  }

  private JMenuItem itemFor(String text, Diagram_LIMO diagram, AbstractElement_LIMO element) {
    JMenuItem item = new JMenuItem(text, TreeIcons.diagramOfKind(diagram.kind()));
    item.addActionListener(e -> show.accept(diagram, element));
    return item;
  }
}
