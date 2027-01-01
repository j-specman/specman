package classman.diagram.common.editor;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/** Lets the user type the text of an element of a diagram into a text field which lies over the text in the diagram,
 * see {@link InlineTextField}. Return or leaving the field gives the element its text, Ctrl+Return and Shift+Return make
 * a line break, Esc leaves the text as it was.
 * @param <T> the kind of element whose text is typed */
public class ElementTextEditor<T> {
    private final DiagramCanvas canvas;
    private final Function<T, InlineTextSpec> specOf;
    private final BiConsumer<T, String> setText;
    protected final Runnable showDiagram;
    private InlineTextField field;
    private Consumer<String> committer;
    private Runnable canceller;

    /** @param specOf tells what the text field needs to know about the text of an element
     * @param setText gives an element the text which was typed
     * @param showDiagram shows the diagram as the editing has it now */
    public ElementTextEditor(DiagramCanvas canvas, Function<T, InlineTextSpec> specOf, BiConsumer<T, String> setText,
                             Runnable showDiagram) {
        this.canvas = canvas;
        this.specOf = specOf;
        this.setText = setText;
        this.showDiagram = showDiagram;
    }

    public boolean isEditing() {
        return field != null;
    }

    /** Starts to edit the text of the element. Nothing happens while another text is being edited. */
    public void start(T element) {
        startPending(element, text -> setText.accept(element, text), () -> { });
    }

    /** Starts to edit the text of an element which is not yet part of the diagram for good.
     * Nothing happens while another text is being edited.
     * @param committer gets the text when the user is done
     * @param cancelAction is run when the user gives up with Esc */
    public void startPending(T element, Consumer<String> committer, Runnable cancelAction) {
        if (field != null) {
            return;
        }
        this.committer = committer;
        this.canceller = cancelAction;
        field = new InlineTextField(canvas, specOf.apply(element), this::commit, this::commit, this::cancel);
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
