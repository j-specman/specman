package classman.diagram.common.render;

import classman.diagram.common.model.v001.BuiltInStereotypes_V001;

/**
 * The icons of the kinds of diagram, which the model explorer shows and which a link to a diagram shows as well, and the
 * neutral icon of every other link. They are drawn on a grid of 16 pixels with lines of one pixel, so they are sharp at
 * 16 and still clean at 32 pixels. The graphics are read once, on first use.
 */
public final class DiagramKindIcons {
    public static final String CLASS_DIAGRAM_RESOURCE = "classman/diagram/common/render/icons/diagram-class.svg";
    public static final String SEQUENCE_DIAGRAM_RESOURCE = "classman/diagram/common/render/icons/diagram-sequence.svg";
    public static final String SKETCH_DIAGRAM_RESOURCE = "classman/diagram/common/render/icons/diagram-sketch.svg";
    public static final String NEUTRAL_LINK_RESOURCE = "classman/diagram/common/render/icons/link.svg";

    private static VectorImage classDiagram;
    private static VectorImage sequenceDiagram;
    private static VectorImage sketchDiagram;
    private static VectorImage neutralLink;

    private DiagramKindIcons() {
    }

    /** @param stereotype the name of the stereotype of a link, null if it has none
     * @return the icon of the kind if the stereotype is a built-in one, else the neutral icon of a link */
    public static synchronized VectorImage ofLink(String stereotype) {
        if (stereotype == null) {
            return neutralLink();
        }
        return switch (stereotype) {
            case BuiltInStereotypes_V001.CLASS_DIAGRAM -> classDiagram();
            case BuiltInStereotypes_V001.SEQUENCE_DIAGRAM -> sequenceDiagram();
            case BuiltInStereotypes_V001.SKETCH_DIAGRAM -> sketchDiagram();
            default -> neutralLink();
        };
    }

    private static VectorImage classDiagram() {
        if (classDiagram == null) {
            classDiagram = VectorImage.ofResource(CLASS_DIAGRAM_RESOURCE);
        }
        return classDiagram;
    }

    private static VectorImage sequenceDiagram() {
        if (sequenceDiagram == null) {
            sequenceDiagram = VectorImage.ofResource(SEQUENCE_DIAGRAM_RESOURCE);
        }
        return sequenceDiagram;
    }

    private static VectorImage sketchDiagram() {
        if (sketchDiagram == null) {
            sketchDiagram = VectorImage.ofResource(SKETCH_DIAGRAM_RESOURCE);
        }
        return sketchDiagram;
    }

    private static VectorImage neutralLink() {
        if (neutralLink == null) {
            neutralLink = VectorImage.ofResource(NEUTRAL_LINK_RESOURCE);
        }
        return neutralLink;
    }
}
