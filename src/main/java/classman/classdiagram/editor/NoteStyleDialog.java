package classman.classdiagram.editor;

import classman.common.editor.StandardColors;
import classman.common.editor.EditorTexts;
import classman.common.model.v001.ElementStyleModel_V001;
import classman.common.model.v001.StyleProperty_V001;
import classman.classdiagram.render.DiagramRenderer;
import classman.common.render.Scene;

import java.awt.Window;
import java.util.List;

/** The style dialog of a note. Its preview is a note with a short text. */
class NoteStyleDialog extends ElementStyleDialog {

  NoteStyleDialog(Window owner, ElementStyleModel_V001 start, DiagramRenderer renderer, List<String> changeSets,
                  EditorTexts texts) {
    super(owner, start, renderer, changeSets, texts, "style.dialog.title.note", StyleProperty_V001.ALL,
      StandardColors.NOTE);
  }

  @Override
  protected Scene previewScene(ElementStyleModel_V001 previewStyle, String changeSet) {
    return NotePreview.scene(renderer, previewStyle, changeSet);
  }
}
