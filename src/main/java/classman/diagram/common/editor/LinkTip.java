package classman.diagram.common.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.LinkTargets;

import java.awt.geom.Point2D;
import java.util.function.Function;

/** The tool tip over a link: its URL, so that the user can see where it leads, and what is wrong if the diagram which it
 * leads to is not in the model. */
public final class LinkTip {
  private final Function<Point2D, LinkModel_V001> linkAt;
  private final LinkTargets targets;
  private final EditorTexts texts;

  /** @param linkAt tells the link at a point of the diagram, null if there is none */
  public LinkTip(Function<Point2D, LinkModel_V001> linkAt, LinkTargets targets, EditorTexts texts) {
    this.linkAt = linkAt;
    this.targets = targets;
    this.texts = texts;
  }

  /** @return the text for the point of the diagram, null if there is no link */
  public String at(Point2D at) {
    LinkModel_V001 link = linkAt.apply(at);
    if (link == null) {
      return null;
    }
    return targets.isBroken(link) ? texts.get("link.problem.unknown") + ": " + link.url : link.url;
  }
}
