package classman.diagram.common.editor.shape;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.InlineTextField;
import classman.diagram.common.editor.InlineTextSpec;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/** Lets the user type the text of a box, an ellipse or a text field into a text field which lies over the text in the
 * diagram, see {@link InlineTextField}. Return or leaving the field gives the shape its text, Ctrl+Return and Shift+Return
 * make a line break, Esc leaves the text as it was. */
public class ShapeTextEditor {
    private final DiagramCanvas canvas;
    private final Function<AbstractShapeModel_V001, InlineTextSpec> specOf;
    private final BiConsumer<AbstractShapeModel_V001, String> setText;
    protected final Runnable showDiagram;
    private InlineTextField field;
    private Consumer<String> committer;
    private Runnable canceller;

    /** @param specOf tells what the text field needs to know about the text of a shape
     * @param setText gives a shape the text which was typed
     * @param showDiagram shows the diagram as the editing has it now */
    public ShapeTextEditor(DiagramCanvas canvas, Function<AbstractShapeModel_V001, InlineTextSpec> specOf,
                           BiConsumer<AbstractShapeModel_V001, String> setText, Runnable showDiagram) {
        this.canvas = canvas;
        this.specOf = specOf;
        this.setText = setText;
        this.showDiagram = showDiagram;
    }

    public boolean isEditing() {
        return field != null;
    }

    /** Starts to edit the text of the shape. Nothing happens while another text is being edited. */
    public void start(AbstractShapeModel_V001 shape) {
        startPending(shape, text -> setText.accept(shape, text), () -> { });
    }

    /** Starts to edit the text of a shape which is not yet part of the diagram for good.
     * Nothing happens while another text is being edited.
     * @param committer gets the text when the user is done
     * @param cancelAction is run when the user gives up with Esc */
    public void startPending(AbstractShapeModel_V001 shape, Consumer<String> committer, Runnable cancelAction) {
        if (field != null) {
            return;
        }
        this.committer = committer;
        this.canceller = cancelAction;
        field = new InlineTextField(canvas, specOf.apply(shape), this::commit, this::commit, this::cancel);
    }

    /** Takes over what is typed, if a text is being edited. */
    public void finish() {
        commit();
    }

    private void commit() {
        if (field == null) {
            return;
        }
        String content = field.content();
        Consumer<String> take = committer;
        close();
        take.accept(content);
        showDiagram.run();
    }

    private void cancel() {
        Runnable cancelAction = canceller;
        close();
        cancelAction.run();
        showDiagram.run();
    }

    /** Closes the field without taking over what was typed, because the diagram has been read anew. */
    public void abandon() {
        if (field != null) {
            close();
        }
    }

    private void close() {
        InlineTextField closing = field;
        field = null;
        closing.remove();
    }
}
