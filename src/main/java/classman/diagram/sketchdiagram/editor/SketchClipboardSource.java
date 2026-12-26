package classman.diagram.sketchdiagram.editor;

import classman.diagram.classdiagram.clipboard.ClassDiagramClipboardContent;
import classman.diagram.classdiagram.clipboard.ClassDiagramTransferable;

import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;

/** Reads the source of a diagram from the clipboard, which the editors of all kinds of diagrams put there. */
final class SketchClipboardSource {
    private SketchClipboardSource() {
    }

    /** @return the source of the diagram on the clipboard, null if there is none or the clipboard can't be read */
    static String read() {
        try {
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            if (!clipboard.isDataFlavorAvailable(ClassDiagramTransferable.CLASS_DIAGRAM_FLAVOR)) {
                return null;
            }
            Object content = clipboard.getData(ClassDiagramTransferable.CLASS_DIAGRAM_FLAVOR);
            return content instanceof ClassDiagramClipboardContent diagram ? diagram.source : null;
        }
        catch (IOException | UnsupportedFlavorException | IllegalStateException clipboardIsNotAvailable) {
            return null;
        }
    }
}
