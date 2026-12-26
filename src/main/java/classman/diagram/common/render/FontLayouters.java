package classman.diagram.common.render;

import classman.model.v001.shared.ElementStyleModel_V001;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

/** One layouter for each font which the elements of a kind use, because a layouter measures texts in its font. */
public final class FontLayouters<T> {
    private final TextMeasurer measurer;
    private final BiFunction<TextMeasurer, TextFont, T> factory;
    private final Map<TextFont, T> layouters = new HashMap<>();

    /** @param factory makes a layouter from a measurer for the font, and the font */
    public FontLayouters(TextMeasurer measurer, BiFunction<TextMeasurer, TextFont, T> factory) {
        this.measurer = measurer;
        this.factory = factory;
    }

    /** @return the layouter for the font of the style */
    public T of(ElementStyleModel_V001 style) {
        return of(TextFont.of(style.font, style.fontSize));
    }

    /** @return the layouter for the font */
    public T of(TextFont font) {
        return layouters.computeIfAbsent(font, key -> factory.apply(measurer.forFont(key), key));
    }
}
