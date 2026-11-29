package classman.sequencediagram.render;

import classman.common.render.ColorMix;
import classman.common.render.StereotypeLook;
import classman.sequencediagram.model.v001.LifelineModel_V001;

import static classman.common.render.DiagramStyle.STROKE;
import static classman.common.render.DiagramStyle.VEILED_MARKED_TEXT;
import static classman.common.render.DiagramStyle.VEILED_STROKE;
import static classman.common.render.DiagramStyle.VEILED_TEXT;
import static classman.common.render.DiagramStyle.VEIL_SHARE;
import static classman.common.render.DiagramStyle.WHITE;
import static classman.sequencediagram.render.SequenceDiagramStyle.HEAD_FILL;

/** The colors of the head of a lifeline: those of the configuration which its stereotype refers to, where it has them,
 * else the defaults. A removed lifeline is veiled and ignores them. A null color is the default of the painter. */
final class LifelineColors {
    /** The fill of the box, or of the round head of an actor's figure. */
    final String fill;
    /** The color of the lines of the box or of the figure. */
    final String stroke;
    /** The color of the stereotype and the type. */
    final String text;
    /** The color of the name. */
    final String name;

    /** @param look what the host knows about the stereotype, null if there is none or it isn't known */
    LifelineColors(LifelineModel_V001 lifeline, StereotypeLook look) {
        if (lifeline.isRemoved()) {
            fill = ColorMix.blend(HEAD_FILL, WHITE, VEIL_SHARE);
            stroke = VEILED_STROKE;
            text = VEILED_TEXT;
            name = VEILED_MARKED_TEXT;
            return;
        }
        fill = look != null && look.background != null ? look.background : HEAD_FILL;
        stroke = look != null && look.border != null ? look.border : STROKE;
        text = look != null ? look.foreground : null;
        name = text;
    }
}
