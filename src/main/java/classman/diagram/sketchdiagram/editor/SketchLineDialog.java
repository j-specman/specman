package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.OutlineControls;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.ElementStyleDialog;
import classman.diagram.common.editor.StandardColors;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.render.SketchDiagramRenderer;

import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Window;
import java.util.List;

/** The style dialog of the lines of a sketch: the shared dialog with the color of the line and, for closed lines, the
 * fill, and below them a row each for the arrowhead at the start and the one at the end (kind and size), the width and
 * the pattern of the line, which are no part of the style model. The preview shows the first selected line. */
final class SketchLineDialog extends ElementStyleDialog {
    private final LineLookChoice look;
    private final ArrowheadControls start;
    private final ArrowheadControls end;
    private final OutlineControls outline;

    static SketchLineDialog of(Component parent, LineFormatting formatting, ElementStyleModel_V001 start,
                               SketchDiagramRenderer renderer, List<String> changeSets, EditorTexts texts) {
        return new SketchLineDialog(SwingUtilities.getWindowAncestor(parent), formatting, start, renderer, changeSets,
            texts, new LineLookChoice());
    }

    private SketchLineDialog(Window owner, LineFormatting formatting, ElementStyleModel_V001 start,
                             SketchDiagramRenderer renderer, List<String> changeSets, EditorTexts texts,
                             LineLookChoice look) {
        super(owner, start, renderer.changePalette(), changeSets, texts, "style.dialog.title.line",
            formatting.styleProperties(), StandardColors.forStereotype(null, null),
            (style, changeSet) -> SketchLinePreview.scene(renderer, formatting.first(), style, look, changeSet));
        this.look = look;
        LineModel_V001 first = formatting.first();
        this.start = new ArrowheadControls(texts, first.startArrowhead, first.startArrowSize, true,
            kind -> look.startArrowhead = kind, size -> look.startArrowSize = size, this::showLookState);
        this.end = new ArrowheadControls(texts, first.endArrowhead, first.endArrowSize, false,
            kind -> look.endArrowhead = kind, size -> look.endArrowSize = size, this::showLookState);
        this.outline = new OutlineControls(texts, first.outline, look.outline, this::showLookState);
        onResetToStandard(() -> {
            this.start.showStandard();
            end.showStandard();
            outline.showStandard();
        });
        appendRow("style.dialog.arrow.start", this.start.panel());
        appendRow("style.dialog.arrow.end", end.panel());
        appendRow("style.dialog.linewidth", outline.widthBox());
        appendRow("style.dialog.pattern", outline.patternBox());
        appendRow("style.dialog.sketchy", outline.sketchyBox());
        showLookState();
    }

    /** Shows the dialog and waits for the user.
     * @return what the user has chosen, null if the user cancels */
    SketchLineChoice chooseLook() {
        ElementStyleModel_V001 style = choose();
        return style == null ? null : new SketchLineChoice(style, look);
    }

    /** Tells the dialog whether the rows of the look show the standard, and shows the preview anew. */
    private void showLookState() {
        extrasChanged(this.start.isStandard() && end.isStandard() && outline.isStandard());
    }
}
