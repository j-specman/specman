package classman.diagram.common.render;

import classman.model.v001.shared.FontFamily_V001;

import java.awt.Font;
import java.util.Objects;

/** A font family with a size and, if wanted, italic: the font of all texts of an element. Bold is not a part of it,
 * because a text is bold in one place (a heading) and not in another. */
public final class TextFont {
    public static final TextFont DEFAULT = new TextFont(FontFamily_V001.ROBOTO, DiagramStyle.FONT_SIZE);

    public final FontFamily_V001 family;
    public final int size;
    public final boolean italic;
    private Font plain;
    private Font bold;

    public TextFont(FontFamily_V001 family, int size) {
        this(family, size, false);
    }

    public TextFont(FontFamily_V001 family, int size, boolean italic) {
        this.family = family;
        this.size = size;
        this.italic = italic;
    }

    /** @return the font with the family and size, a part which is null is the default one */
    public static TextFont of(FontFamily_V001 family, Integer size) {
        return new TextFont(family != null ? family : DEFAULT.family, size != null ? size : DEFAULT.size);
    }

    /** @return the same font, italic or upright */
    public TextFont withItalic(boolean isItalic) {
        return new TextFont(family, size, isItalic);
    }

    /** @return the Java2D font, which is made once */
    public synchronized Font awtFont(boolean isBold) {
        if (plain == null) {
            plain = DiagramFonts.of(family, false, italic, size);
            bold = DiagramFonts.of(family, true, italic, size);
        }
        return isBold ? bold : plain;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TextFont font && font.family == family && font.size == size && font.italic == italic;
    }

    @Override
    public int hashCode() {
        return Objects.hash(family, size, italic);
    }
}
