package classman.sketchdiagram.model.v001.io;

import classman.common.model.v001.ElementStyleModel_V001;
import classman.common.model.v001.StyleProperty_V001;
import classman.common.model.v001.io.StyleEntry_V001;
import classman.common.model.v001.io.StyleReader_V001;
import classman.sketchdiagram.model.v001.SketchDiagram_V001Lexer;
import classman.sketchdiagram.model.v001.SketchDiagram_V001Parser.StyleEntryContext;
import classman.sketchdiagram.model.v001.SketchDiagram_V001Parser.StyleSpecContext;
import org.antlr.v4.runtime.Token;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Reads the style(...) of an element out of the parse tree. The checks are those of the shared
 * {@link StyleReader_V001}. */
class SketchStyleReader_V001 {
    private final StyleReader_V001<SketchDiagramParseException> reader;

    /** @param elementWord what the element is called in the messages, like "box"
     * @param properties the parts of a style which the element has */
    SketchStyleReader_V001(String elementWord, Set<StyleProperty_V001> properties) {
        this.reader = new StyleReader_V001<>(elementWord, properties, SketchDiagramParseException::new);
    }

    /** @return the style, a standard one if there is no style(...)
     * @throws SketchDiagramParseException see {@link StyleReader_V001#read} */
    ElementStyleModel_V001 read(StyleSpecContext spec) throws SketchDiagramParseException {
        List<StyleEntry_V001> entries = new ArrayList<>();
        if (spec != null) {
            for (StyleEntryContext entry : spec.styleEntry()) {
                entries.add(new StyleEntry_V001(propertyOf(entry), entry.getStart(), valueOf(entry)));
            }
        }
        return reader.read(entries);
    }

    private static Token valueOf(StyleEntryContext entry) {
        if (entry.FONT() != null) {
            return entry.word().getStart();
        }
        if (entry.FONTSIZE() != null) {
            return entry.NUMBER().getSymbol();
        }
        return entry.QUOTED_STRING().getSymbol();
    }

    private static StyleProperty_V001 propertyOf(StyleEntryContext entry) {
        if (entry.FONT() != null) {
            return StyleProperty_V001.FONT;
        }
        if (entry.FONTSIZE() != null) {
            return StyleProperty_V001.FONT_SIZE;
        }
        switch (entry.colorKey.getType()) {
            case SketchDiagram_V001Lexer.FILL:
                return StyleProperty_V001.FILL;
            case SketchDiagram_V001Lexer.TEXTCOLOR:
                return StyleProperty_V001.TEXT_COLOR;
            default:
                return StyleProperty_V001.LINE_COLOR;
        }
    }
}
