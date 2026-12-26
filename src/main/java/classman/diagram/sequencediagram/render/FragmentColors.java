package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;

import static classman.diagram.common.render.DiagramStyle.STROKE;
import static classman.diagram.common.render.DiagramStyle.VEILED_STROKE;
import static classman.diagram.common.render.DiagramStyle.VEILED_TEXT;

/** The colors of a fragment: its own style where it has a color, else those of the configuration which its stereotype
 * refers to, where it has them, else the defaults. A removed fragment has its lines and texts veiled. */
final class FragmentColors {
    /** The background of the pentagon and of the operands which no change set marks, null if there is none. */
    final String fill;
    /** The color of the lines of the box and of the pentagon. */
    final String line;
    /** The color of the texts, null for the default of the painter. */
    final String text;

    /** @param look what the host knows about the stereotype, null if there is none or it isn't known */
    FragmentColors(FragmentModel_V001 fragment, StereotypeLook look) {
        ElementStyleModel_V001 style = fragment.style;
        boolean isRemoved = fragment.isRemoved();
        fill = first(style.fill, look == null ? null : look.background);
        line = isRemoved ? VEILED_STROKE : first(first(style.lineColor, look == null ? null : look.border), STROKE);
        text = isRemoved ? VEILED_TEXT : first(style.textColor, look == null ? null : look.foreground);
    }

    /** @return the color of a text which is veiled if its own part of the fragment is removed, else the usual one */
    String textColor(boolean isPartRemoved) {
        return isPartRemoved ? VEILED_TEXT : text;
    }

    private static String first(String own, String fromConfiguration) {
        return own != null ? own : fromConfiguration;
    }
}
