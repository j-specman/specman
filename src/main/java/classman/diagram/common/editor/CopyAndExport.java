package classman.diagram.common.editor;

import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneBitmap;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.datatransfer.Transferable;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.function.BiFunction;

/** Copying the diagram to the clipboard and exporting it to a file, which every editor window offers the same way: in
 * the zoom which is set now, without the marks of the editing. */
public class CopyAndExport {
    private final Component window;
    private final EditorTexts texts;
    private final DiagramCanvas canvas;
    private final String titleKey;
    private final BiFunction<String, BufferedImage, Transferable> clipboardContent;

    /** @param titleKey the key of the title of the dialog which tells that the clipboard is not available
     * @param clipboardContent makes what is put on the clipboard from the source and the picture of the diagram */
    public CopyAndExport(Component window, EditorTexts texts, DiagramCanvas canvas, String titleKey,
                         BiFunction<String, BufferedImage, Transferable> clipboardContent) {
        this.window = window;
        this.texts = texts;
        this.canvas = canvas;
        this.titleKey = titleKey;
        this.clipboardContent = clipboardContent;
    }

    /** Puts the diagram on the clipboard: as a picture, and as source for pasting it as a diagram. */
    public void copy(Scene plainScene, String source) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                clipboardContent.apply(source, SceneBitmap.of(plainScene, canvas.zoom())), null);
        }
        catch (IllegalStateException clipboardIsBusy) {
            JOptionPane.showMessageDialog(window, texts.get("copy.failed"), texts.get(titleKey),
                JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Asks for a file and writes the diagram to it. */
    public void export(Scene plainScene, String source) {
        ExportFileChooser chooser = new ExportFileChooser(texts);
        File file = chooser.choose(window);
        if (file == null) {
            return;
        }
        try {
            new DiagramExporter(plainScene, canvas.zoom(), source).write(chooser.format(), file);
        }
        catch (IOException problem) {
            JOptionPane.showMessageDialog(window, texts.get("export.failed") + "\n" + problem.getMessage(),
                texts.get("export.title"), JOptionPane.ERROR_MESSAGE);
        }
    }
}
