package classman.sketchdiagram.editor;

import classman.common.editor.EditorHost;
import classman.sketchdiagram.render.SketchDiagramRenderer;

import java.util.List;

/** What the sketch diagram editor needs from the application it runs in, on top of what every diagram editor needs. */
public interface SketchEditorHost extends EditorHost {
    /** @return the renderer which knows the colors of the host's change sets and the words of its language */
    SketchDiagramRenderer renderer();

    /** @return the names of all change sets which the host knows, so that the editor can show what their colors look
     * like */
    List<String> changeSets();
}
