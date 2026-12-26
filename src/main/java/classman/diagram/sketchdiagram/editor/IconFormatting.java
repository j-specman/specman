package classman.diagram.sketchdiagram.editor;

import classman.diagram.sketchdiagram.model.v001.IconModel_V001;

import java.util.List;

/** The look of the selected icons: the opacity which they have in common, which the menu shows, and changing it for all
 * of them. */
final class IconFormatting {
    /** The opacities which the menu offers, in percent. */
    static final int[] OPACITY_STEPS = {100, 70, 40, 20};

    private final List<IconModel_V001> icons;

    IconFormatting(List<IconModel_V001> icons) {
        this.icons = icons;
    }

    boolean isEmpty() {
        return icons.isEmpty();
    }

    /** @return the opacity which all icons have, null if they differ or there is no icon */
    Integer commonOpacity() {
        if (icons.isEmpty()) {
            return null;
        }
        int common = icons.get(0).opacity;
        return icons.stream().allMatch(icon -> icon.opacity == common) ? common : null;
    }

    /** @return true if an icon looks different now */
    boolean setOpacity(int opacity) {
        boolean changed = false;
        for (IconModel_V001 icon : icons) {
            changed |= icon.opacity != opacity;
            icon.opacity = opacity;
        }
        return changed;
    }
}
