package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.InlineTextField;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;

import java.util.function.Consumer;

/** Lets the user type the text of a box, an ellipse or a text field into a text field which lies over the text in the
 * diagram, see {@link InlineTextField}. Return or leaving the field gives the shape its text, Ctrl+Return and Shift+Return
 * make a line break, Esc leaves the text as it was. A text field which has just been put on the diagram is open at once;
 * if it is empty when the user is done, it is dropped again. */
class SketchTextEditor {
    private final DiagramCanvas canvas;
    private final SketchDiagramEditing editing;
    private final Runnable showDiagram;
    private InlineTextField field;
    private Consumer<String> committer;
    private Runnable canceller;

    /** @param showDiagram shows the diagram as the editing has it now */
    SketchTextEditor(DiagramCanvas canvas, SketchDiagramEditing editing, Runnable showDiagram) {
        this.canvas = canvas;
        this.editing = editing;
        this.showDiagram = showDiagram;
    }

    boolean isEditing() {
        return field != null;
    }

    /** Starts to edit the text of the shape. Nothing happens while another text is being edited. */
    void start(AbstractShapeModel_V001 shape) {
        if (field != null) {
            return;
        }
        open(shape, text -> editing.setText(shape, text), () -> { });
    }

    /** Puts a text field without a text at the point of the diagram and starts to type the text. Nothing happens while
     * another text is being edited. */
    void startNewTextField(int x, int y) {
        if (field != null) {
            return;
        }
        startTypingIntoPendingTextField(editing.newTextField(x, y));
    }

    /** Starts to type the text of a text field which has just been put on the diagram, which it has to be given or be
     * dropped when the user is done. Nothing happens while another text is being edited. */
    void startTypingIntoPendingTextField(AbstractShapeModel_V001 textField) {
        if (field != null) {
            return;
        }
        showDiagram.run();
        open(textField, editing::completeTextField, editing::cancelPendingTextField);
    }

    private void open(AbstractShapeModel_V001 shape, Consumer<String> setText, Runnable cancelAction) {
        committer = setText;
        canceller = cancelAction;
        field = new InlineTextField(canvas, editing.textSpecOf(shape), this::commit, this::commit, this::cancel);
    }

    private void commit() {
        if (field == null) {
            return;
        }
        String content = field.content();
        Consumer<String> setText = committer;
        close();
        setText.accept(content);
        showDiagram.run();
    }

    private void cancel() {
        Runnable cancelAction = canceller;
        close();
        cancelAction.run();
        showDiagram.run();
    }

    /** Closes the field without taking over what was typed, because the diagram has been read anew. */
    void abandon() {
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
