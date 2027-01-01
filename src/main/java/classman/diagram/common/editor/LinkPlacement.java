package classman.diagram.common.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.LocalDiagramUrl_V001;

/** The links which the user makes by dropping diagrams from the explorer into a diagram. */
public final class LinkPlacement {
  /** How far below the one before the link of the next dropped diagram is put, in the units of the diagram. */
  public static final int DROP_STEP = 80;

  private LinkPlacement() {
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
