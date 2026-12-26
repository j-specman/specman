package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.render.Scene;

/** What a part of a sketch puts on the clipboard: a sketch diagram of its own, as source and as scene for the picture. */
final class SketchClip {
    final String source;
    final Scene scene;

    SketchClip(String source, Scene scene) {
        this.source = source;
        this.scene = scene;
    }
}
