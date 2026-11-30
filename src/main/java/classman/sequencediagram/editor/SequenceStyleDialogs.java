package classman.sequencediagram.editor;

import classman.common.editor.EditorTexts;
import classman.common.editor.ElementStyleDialog;
import classman.common.editor.StandardColors;
import classman.common.model.v001.ElementStyleModel_V001;
import classman.common.model.v001.StyleProperty_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.render.SequenceDiagramRenderer;

import javax.swing.SwingUtilities;
import java.awt.Component;
import java.util.List;

/** The style dialogs of the sequence diagram: the shared dialog with what is specific for the elements of the form, its
 * parts, its standard colors and its preview. */
final class SequenceStyleDialogs {

  private SequenceStyleDialogs() {
  }

  /** @return the dialog for a note, whose preview is a note with a short text */
  static ElementStyleDialog forNote(Component parent, ElementStyleModel_V001 start, SequenceDiagramRenderer renderer,
                                    List<String> changeSets, EditorTexts texts) {
    return new ElementStyleDialog(SwingUtilities.getWindowAncestor(parent), start, renderer.changePalette(),
      changeSets, texts, "style.dialog.title.note", StyleProperty_V001.ALL, StandardColors.NOTE,
      (style, changeSet) -> SequenceNotePreview.scene(renderer, style, changeSet));
  }

  /** @return the dialog for a lifeline, whose preview is a lifeline of the same kind with the stereotype of the
   * lifeline, so that the colors of the configuration which the stereotype may refer to show in the preview and are what
   * "default" means */
  static ElementStyleDialog forLifeline(Component parent, LifelineModel_V001 lifeline, ElementStyleModel_V001 start,
                                        SequenceDiagramRenderer renderer, List<String> changeSets, EditorTexts texts) {
    return new ElementStyleDialog(SwingUtilities.getWindowAncestor(parent), start, renderer.changePalette(),
      changeSets, texts, "style.dialog.title.lifeline", StyleProperty_V001.ALL,
      StandardColors.forStereotype(renderer.standardHeadFill(), renderer.stereotypeLookOf(lifeline.stereotype)),
      (style, changeSet) -> SequenceLifelinePreview.scene(renderer, style, changeSet, lifeline.kind,
        lifeline.stereotype));
  }
}
