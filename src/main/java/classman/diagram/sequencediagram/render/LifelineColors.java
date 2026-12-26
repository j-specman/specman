package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StyleColors;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;

import static classman.diagram.common.render.DiagramStyle.STROKE;
import static classman.diagram.common.render.DiagramStyle.VEILED_MARKED_TEXT;
import static classman.diagram.common.render.DiagramStyle.VEILED_STROKE;
import static classman.diagram.common.render.DiagramStyle.VEILED_TEXT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.HEAD_FILL;

/** The colors of the head of a lifeline: its own style where it has a color, else those of the configuration which its
 * stereotype refers to, where it has them, else the defaults. A removed lifeline has them veiled. A null color is the
 * default of the painter. The activations of the lifeline have the fill and the line color of the head too. */
final class LifelineColors {
    /** The fill of the box, or of the round head of an actor's figure. */
    final String fill;
    /** The color of the lines of the box or of the figure. */
    final String stroke;
    /** The color of the stereotype and the type. */
    final String text;
    /** The color of the name. */
    final String name;
    private final StyleColors colors;
    private final boolean isRemoved;

    /** @param look what the host knows about the stereotype, null if there is none or it isn't known */
    LifelineColors(LifelineModel_V001 lifeline, StereotypeLook look) {
        ElementStyleModel_V001 style = lifeline.style;
        colors = new StyleColors(
            first(style.fill, look == null ? null : look.background),
            first(style.lineColor, look == null ? null : look.border),
            first(style.textColor, look == null ? null : look.foreground),
            HEAD_FILL, STROKE, VEILED_STROKE);
        isRemoved = lifeline.isRemoved();
        fill = colors.fill(isRemoved);
        stroke = colors.line(isRemoved);
        text = colors.text(isRemoved, VEILED_TEXT);
        name = colors.markedText(isRemoved, VEILED_MARKED_TEXT);
    }

    /** @param isBarRemoved true if the activation is removed itself; one on a removed lifeline is veiled anyway
     * @return the fill of a bar of the lifeline, the one of the head */
    String barFill(boolean isBarRemoved) {
        return colors.fill(isRemoved || isBarRemoved);
    }

    /** @param isBarRemoved true if the activation is removed itself; one on a removed lifeline is veiled anyway
     * @return the line color of a bar of the lifeline, the one of the head */
    String barStroke(boolean isBarRemoved) {
        return colors.line(isRemoved || isBarRemoved);
    }

    private static String first(String own, String fromConfiguration) {
        return own != null ? own : fromConfiguration;
    }
}
