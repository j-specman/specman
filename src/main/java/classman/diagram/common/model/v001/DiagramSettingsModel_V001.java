package classman.diagram.common.model.v001;

/** What the editor of a diagram remembers about it, in the settings { ... } at the start of its source. It belongs to the
 * way the diagram is worked on and not to the picture, so the renderer ignores it. A setting which is null is not in
 * the source. */
public class DiagramSettingsModel_V001 {
    /** The zoom of the editor in percent when it was left last. */
    public Integer zoom;
    /** The distance of the grid points of the editor in pixels, which the editor snaps to; only a sketch diagram has one. */
    public Integer grid;

    /** @return true if there is nothing to write, so that the source has no settings at all */
    public boolean isEmpty() {
        return zoom == null && grid == null;
    }
}
