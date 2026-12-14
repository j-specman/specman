package classman.sketchdiagram.editor;

import classman.common.editor.EditorTexts;
import classman.common.editor.PaletteVariant;
import classman.common.render.Scene;
import classman.common.render.SceneIcon;
import classman.common.render.SceneVectorImage;
import classman.common.render.VectorImage;

import javax.swing.Icon;
import java.util.List;

/** A choice of the button for icons: the icon of a configuration of the host, which is also its text. */
final class IconVariant extends PaletteVariant<String> {
    private final VectorImage image;

    IconVariant(String configName, VectorImage image) {
        super(configName, configName, null);
        this.image = image;
    }

    @Override
    public Icon icon(int size) {
        Scene scene = new Scene(List.of(new SceneVectorImage(0, 0, size, size, image)), 0, 0, size, size);
        return new SceneIcon(scene, size, size);
    }

    @Override
    public String label(EditorTexts texts) {
        return value;
    }

    @Override
    public String creationHint(EditorTexts texts) {
        return texts.get("palette.create.icon") + ": " + value;
    }
}
