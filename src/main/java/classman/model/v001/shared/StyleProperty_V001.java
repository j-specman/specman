package classman.model.v001.shared;

import java.util.EnumSet;
import java.util.Set;

/** The parts of an {@link ElementStyleModel_V001}. Which of them an element has depends on what it is: a relation has
 * no background. */
public enum StyleProperty_V001 {
    FILL("fill"),
    TEXT_COLOR("textcolor"),
    LINE_COLOR("linecolor"),
    FONT("font"),
    FONT_SIZE("fontsize");

    /** What classes and notes have. */
    public static final Set<StyleProperty_V001> ALL = EnumSet.allOf(StyleProperty_V001.class);
    /** What relations have. */
    public static final Set<StyleProperty_V001> WITHOUT_FILL = EnumSet.complementOf(EnumSet.of(FILL));

    private final String keyword;

    StyleProperty_V001(String keyword) {
        this.keyword = keyword;
    }

    /** @return the key of the part in style(...) of the text format */
    public String keyword() {
        return keyword;
    }

    /** @return the part with the key
     * @throws IllegalStateException if there is none, which the grammar doesn't let through */
    public static StyleProperty_V001 ofKeyword(String keyword) {
        for (StyleProperty_V001 property : values()) {
            if (property.keyword.equals(keyword)) {
                return property;
            }
        }
        throw new IllegalStateException("Unknown style key: " + keyword);
    }
}
