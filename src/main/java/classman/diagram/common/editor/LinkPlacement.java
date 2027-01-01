package classman.diagram.common.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.LocalDiagramUrl_V001;

import java.util.List;
import java.util.function.Consumer;

/** The links which the user makes by dropping diagrams from the explorer into a diagram. */
public final class LinkPlacement {
  /** How far below the one before the link of the next dropped diagram is put, in the units of the diagram. */
  public static final int DROP_STEP = 80;

  private LinkPlacement() {
  }

  /** Makes a link to each diagram, the first with its top left corner at the point and every next one below the one
   * before, and hands each to the editor to put into the diagram, with an ID and marked as added if it is tracked.
   * @return the last link, null without diagrams */
  public static LinkModel_V001 linksTo(List<HostDiagram> diagrams, int x, int y, Consumer<LinkModel_V001> put) {
    LinkModel_V001 last = null;
    int top = Math.max(0, y);
    for (HostDiagram diagram : diagrams) {
      last = linkTo(diagram, x, top);
      put.accept(last);
      top += DROP_STEP;
    }
    return last;
  }

  /** @return a link to the diagram with its top left corner at the point, not left of or above the diagram: with the
   * name and the kind which the diagram has now, and no ID yet */
  public static LinkModel_V001 linkTo(HostDiagram diagram, int x, int y) {
    LinkModel_V001 link = new LinkModel_V001(Math.max(0, x), Math.max(0, y),
      new LocalDiagramUrl_V001(diagram.id(), diagram.name()).url());
    link.stereotype = diagram.kind();
    return link;
  }
}
