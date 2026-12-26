package classman.diagram.sketchdiagram.model.v001;

import classman.model.v001.shared.StyleProperty_V001;

import java.util.EnumSet;
import java.util.Set;

/** Text without an outline. It can have a background. */
public class TextFieldModel_V001 extends AbstractShapeModel_V001 {
    public static final Set<StyleProperty_V001> STYLE_PROPERTIES =
        EnumSet.complementOf(EnumSet.of(StyleProperty_V001.LINE_COLOR));

    public TextFieldModel_V001(int x, int y, int width) {
        super(x, y, width);
    }

    @Override
    public Set<StyleProperty_V001> styleProperties() {
        return STYLE_PROPERTIES;
    }
}
