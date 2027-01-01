package classman.diagram.common.render;

import classman.diagram.common.model.v001.LinkModel_V001;

import java.awt.geom.Rectangle2D;

/** Where a link is drawn, and the link: the frame is the rectangle which the whole link takes, without the mark of a
 * change. Whoever has to find the link with the mouse, or lead a line to it, or know where it leads, asks for it. */
public class LinkArea {
    public final LinkModel_V001 link;
    public final Rectangle2D.Double frame;

    public LinkArea(LinkModel_V001 link, Rectangle2D.Double frame) {
        this.link = link;
        this.frame = frame;
    }
}
