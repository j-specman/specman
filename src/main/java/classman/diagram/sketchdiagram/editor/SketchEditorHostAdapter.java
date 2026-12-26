package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.DelegatingEditorHost;
import classman.diagram.common.editor.EditorHost;
import classman.diagram.common.render.VectorImage;
import classman.diagram.sketchdiagram.render.SketchDiagramRenderer;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The host of the sketch diagram editor: what every editor gets from the general host, plus the renderer and what only
 * the sketch diagram editor asks the application for. */
public final class SketchEditorHostAdapter extends DelegatingEditorHost implements SketchEditorHost {
    private final SketchDiagramRenderer renderer;
    private final Supplier<List<String>> changeSets;
    private final Supplier<Map<String, VectorImage>> icons;

    public SketchEditorHostAdapter(EditorHost base, SketchDiagramRenderer renderer,
                                   Supplier<List<String>> changeSets, Supplier<Map<String, VectorImage>> icons) {
        super(base);
        this.renderer = renderer;
        this.changeSets = changeSets;
        this.icons = icons;
    }

    @Override
    public SketchDiagramRenderer renderer() {
        return renderer;
    }

    @Override
    public List<String> changeSets() {
        return changeSets.get();
    }

    @Override
    public Map<String, VectorImage> icons() {
        return icons.get();
    }
}
