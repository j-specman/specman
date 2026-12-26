package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.CopyAndExport;

import java.awt.geom.Point2D;

/** Cut, copy and paste of the elements of a sketch diagram, for the keys and for the menu. */
final class SketchClipboardActions {
    private final SketchDiagramEditing editing;
    private final CopyAndExport copyAndExport;

    SketchClipboardActions(SketchDiagramEditing editing, CopyAndExport copyAndExport) {
        this.editing = editing;
        this.copyAndExport = copyAndExport;
    }

    /** The selected elements as a sketch diagram of their own, the whole diagram if nothing is selected. */
    void copySelectionOrDiagram() {
        SketchClip clip = editing.clipOfSelection();
        if (clip == null) {
            copyAndExport.copy(editing.plainScene(), editing.source());
        }
        else {
            copyAndExport.copy(clip.scene, clip.source);
        }
    }

    void cutSelection() {
        SketchClip clip = editing.clipOfSelection();
        if (clip != null) {
            copyAndExport.copy(clip.scene, clip.source);
            editing.deleteSelected();
        }
    }

    /** Pastes next to the originals, as the key does. */
    void paste() {
        String source = SketchClipboardSource.read();
        if (source != null) {
            editing.paste(source);
        }
    }

    /** Pastes with the top left corner of the pasted elements at the point, snapped to the grid. */
    void pasteAt(Point2D at) {
        String source = SketchClipboardSource.read();
        if (source != null) {
            editing.pasteAt(source, at);
        }
    }

    /** @return true if the clipboard has a diagram which can be pasted */
    boolean canPaste() {
        return SketchClipboardSource.read() != null;
    }
}
