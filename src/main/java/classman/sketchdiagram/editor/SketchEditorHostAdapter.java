package classman.sketchdiagram.editor;

import classman.common.editor.DelegatingEditorHost;
import classman.common.editor.EditorHost;
import classman.sketchdiagram.render.SketchDiagramRenderer;

import java.util.List;
import java.util.function.Supplier;

/** The host of the sketch diagram editor: what every editor gets from the general host, plus the renderer and what only
 * the sketch diagram editor asks the application for. */
public final class SketchEditorHostAdapter extends DelegatingEditorHost implements SketchEditorHost {
    private final SketchDiagramRenderer renderer;
    private final Supplier<List<String>> changeSets;

    public SketchEditorHostAdapter(EditorHost base, SketchDiagramRenderer renderer,
                                   Supplier<List<String>> changeSets) {
        super(base);
        this.renderer = renderer;
        this.changeSets = changeSets;
    }

    @Override
    public SketchDiagramRenderer renderer() {
        return renderer;
    }

    @Override
    public List<String> changeSets() {
        return changeSets.get();
    }
}
