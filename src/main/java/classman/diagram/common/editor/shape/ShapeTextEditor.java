package classman.diagram.common.editor.shape;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.ElementTextEditor;
import classman.diagram.common.editor.InlineTextSpec;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;

import java.util.function.BiConsumer;
import java.util.function.Function;

/** Lets the user type the text of a box, an ellipse or a text field into a text field which lies over the text in the
 * diagram. */
public class ShapeTextEditor extends ElementTextEditor<AbstractShapeModel_V001> {

    /** @param specOf tells what the text field needs to know about the text of a shape
     * @param setText gives a shape the text which was typed
     * @param showDiagram shows the diagram as the editing has it now */
    public ShapeTextEditor(DiagramCanvas canvas, Function<AbstractShapeModel_V001, InlineTextSpec> specOf,
                           BiConsumer<AbstractShapeModel_V001, String> setText, Runnable showDiagram) {
        super(canvas, specOf, setText, showDiagram);
    }
}
