package classman.diagram.common.render.shape;

import classman.diagram.common.render.StereotypeLook;

/** Why an icon of a sketch diagram shows the problem icon instead of its picture. */
public enum IconProblem {
    /** The icon shows its picture. */
    NONE,
    /** The host has no configuration of that name. */
    UNKNOWN,
    /** The configuration of that name has no icon. */
    WITHOUT_ICON;

    /** @param look what the host knows about the configuration the icon names, null if it knows none */
    public static IconProblem of(StereotypeLook look) {
        if (look == null) {
            return UNKNOWN;
        }
        return look.icon == null ? WITHOUT_ICON : NONE;
    }
}
