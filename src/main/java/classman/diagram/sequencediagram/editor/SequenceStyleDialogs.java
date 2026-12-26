package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.ElementStyleDialog;
import classman.diagram.common.editor.StandardColors;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;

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

  /** @return the dialog for a fragment, whose preview is an alt with two operands. The fill is the background of the
   * pentagon and of the operands which no change set marks, so the preview of a new fragment shows it at the pentagon
   * only. */
  static ElementStyleDialog forFragment(Component parent, FragmentModel_V001 fragment, ElementStyleModel_V001 start,
                                        SequenceDiagramRenderer renderer,
                                        List<String> changeSets, EditorTexts texts) {
    return new ElementStyleDialog(SwingUtilities.getWindowAncestor(parent), start, renderer.changePalette(),
      changeSets, texts, "style.dialog.title.fragment", StyleProperty_V001.ALL,
      StandardColors.forStereotype(DiagramStyle.WHITE, renderer.stereotypeLookOf(fragment.stereotype)),
      (style, changeSet) -> SequenceFragmentPreview.scene(renderer, style, changeSet, fragment.stereotype));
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
