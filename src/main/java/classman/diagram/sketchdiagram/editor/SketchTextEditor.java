package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.ShapeTextEditor;
import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.ElementTextEditor;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;

/** The text editor of the sketch, which also types into a text field which has just been put on the diagram: if it is
 * empty when the user is done, it is dropped again. */
class SketchTextEditor extends ShapeTextEditor {
    private final SketchDiagramEditing editing;
    private final ElementTextEditor<LinkModel_V001> linkName;

    /** @param showDiagram shows the diagram as the editing has it now */
    SketchTextEditor(DiagramCanvas canvas, SketchDiagramEditing editing, Runnable showDiagram) {
        super(canvas, editing::textSpecOf, editing::setText, showDiagram);
        this.editing = editing;
        this.linkName = new ElementTextEditor<>(canvas, editing.linkEditing()::nameSpecOf,
            editing.linkEditing()::setName, showDiagram);
    }

    @Override
    public boolean isEditing() {
        return super.isEditing() || linkName.isEditing();
    }

    @Override
    public void abandon() {
        super.abandon();
        linkName.abandon();
    }

    /** Starts to edit the name of the link. Nothing happens while another text is being edited, or if a change set
     * has removed the link. */
    void startLinkName(LinkModel_V001 link) {
        if (!isEditing() && !link.isRemoved()) {
            linkName.start(link);
        }
    }

    /** Puts a text field without a text at the point of the diagram and starts to type the text. Nothing happens while
     * another text is being edited. */
    void startNewTextField(int x, int y) {
        if (isEditing()) {
            return;
        }
        startTypingIntoPendingTextField(editing.newTextField(x, y));
    }

    /** Starts to type the text of a text field which has just been put on the diagram, which it has to be given or be
     * dropped when the user is done. Nothing happens while another text is being edited. */
    void startTypingIntoPendingTextField(AbstractShapeModel_V001 textField) {
        if (isEditing()) {
            return;
        }
        showDiagram.run();
        startPending(textField, editing::completeTextField, editing::cancelPendingTextField);
    }
}
