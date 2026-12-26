package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.EditorHost;
import classman.diagram.common.render.VectorImage;
import classman.diagram.sketchdiagram.render.SketchDiagramRenderer;

import java.util.List;
import java.util.Map;

/** What the sketch diagram editor needs from the application it runs in, on top of what every diagram editor needs. */
public interface SketchEditorHost extends EditorHost {
    /** @return the renderer which knows the colors of the host's change sets and the words of its language */
    SketchDiagramRenderer renderer();

    /** @return the names of all change sets which the host knows, so that the editor can show what their colors look
     * like */
    List<String> changeSets();

    /** @return the icons of the configurations of the host which have one, by the name of the configuration, in the order
     * the host lists them; empty if there is none, in which case the editor has no button for icons */
    Map<String, VectorImage> icons();
}
