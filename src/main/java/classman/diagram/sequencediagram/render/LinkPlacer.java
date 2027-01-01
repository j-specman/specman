package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.FontLayouters;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.LinkBoxLayout;
import classman.diagram.common.render.LinkLayouter;
import classman.diagram.common.render.LinkTargets;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.common.model.v001.LinkModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Puts the links where their places say. A link has no arrangement logic, its place is required. */
class LinkPlacer {
    private final FontLayouters<LinkLayouter> layouters;

    /** @param measurer the measurer of the diagram, which gives one for the font of the links */
    LinkPlacer(TextMeasurer measurer, ChangePalette palette, LinkTargets targets) {
        this.layouters = new FontLayouters<>(measurer,
            (fontMeasurer, font) -> new LinkLayouter(fontMeasurer, palette, font, targets));
    }

    /** @param covered the area of what is laid out so far, null if there is nothing */
    PlacedLinks place(List<LinkModel_V001> links, Rectangle2D.Double covered) {
        List<AbstractSceneElement> elements = new ArrayList<>();
        List<LinkArea> areas = new ArrayList<>();
        Rectangle2D.Double area = covered;
        for (LinkModel_V001 link : links) {
            LinkBoxLayout layout = layouters.of(TextFont.DEFAULT).layout(link);
            elements.addAll(layout.placedAt(link.x, link.y));
            areas.add(new LinkArea(link, new Rectangle2D.Double(link.x, link.y, layout.width, layout.height),
                layout.hullAt(link.x, link.y)));
            area = BoxGeometry.union(area, layout.coveredAt(link.x, link.y));
        }
        return new PlacedLinks(elements, areas, area);
    }
}
