package classman.diagram.sketchdiagram.model.v001;

/** The picture of a configuration of the host which has an icon (a meta tag), in a rectangle. It has no text, no
 * outline and no style: what the configuration says about colors and label doesn't count. */
public class IconModel_V001 extends AbstractShapeModel_V001 {
    /** The name of the configuration whose icon is shown. */
    public String iconName;
    /** The ID of the stereotype of the profile of a model file whose icon this shows, null if the name is all there is. */
    public String stereotypeId;
    /** How many percent of its colors the icon keeps, 100 for the picture as it is. */
    public int opacity = FULL_OPACITY;

    public static final int FULL_OPACITY = 100;

    public IconModel_V001(int x, int y, int width, int height, String iconName) {
        super(x, y, width);
        this.height = height;
        this.iconName = iconName;
    }
}
