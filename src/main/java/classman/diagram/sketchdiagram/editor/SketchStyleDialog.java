package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.ElementStyleDialog;
import classman.diagram.common.editor.StandardColors;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.render.SketchDiagramRenderer;
import classman.diagram.sketchdiagram.render.SketchDiagramStyle;

import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.List;

/** The style dialog of the shapes of a sketch: the shared dialog, offering the parts of the style which all selected
 * shapes have, below the font size a row with the check boxes for bold and italic, and, if a box or an ellipse is among
 * the shapes, the width and the pattern of the outline. These are no part of the style model. The preview shows the
 * first selected shape. */
final class SketchStyleDialog extends ElementStyleDialog {
    private final ShapeFontChoice fontChoice;
    private final OutlineChoice outlineChoice;
    private final JCheckBox boldBox;
    private final JCheckBox italicBox;
    private final OutlineControls outline;

    static SketchStyleDialog of(Component parent, ShapeFormatting formatting, ElementStyleModel_V001 start,
                                SketchDiagramRenderer renderer, List<String> changeSets, EditorTexts texts) {
        return new SketchStyleDialog(SwingUtilities.getWindowAncestor(parent), formatting, start, renderer, changeSets,
            texts, new ShapeFontChoice(), new OutlineChoice());
    }

    private SketchStyleDialog(Window owner, ShapeFormatting formatting, ElementStyleModel_V001 start,
                              SketchDiagramRenderer renderer, List<String> changeSets, EditorTexts texts,
                              ShapeFontChoice fontChoice, OutlineChoice outlineChoice) {
        super(owner, start, renderer.changePalette(), changeSets, texts, "style.dialog.title.shape",
            formatting.commonStyleProperties(), standardColorsOf(formatting.first()),
            (style, changeSet) -> SketchShapePreview.scene(renderer, formatting.first(), style, changeSet,
                fontChoice.boldOr(formatting.first().bold), fontChoice.italicOr(formatting.first().italic),
                outlineChoice));
        this.fontChoice = fontChoice;
        this.outlineChoice = outlineChoice;
        this.boldBox = fontBox(texts.get("menu.sketch.bold"), formatting.allBold(), Font.BOLD);
        this.italicBox = fontBox(texts.get("menu.sketch.italic"), formatting.allItalic(), Font.ITALIC);
        AbstractOutlinedShapeModel_V001 outlined = formatting.firstOutlined();
        this.outline = outlined == null ? null
            : new OutlineControls(texts, outlined.outline, outlineChoice, this::showExtrasState);
        boldBox.addActionListener(e -> {
            fontChoice.bold = boldBox.isSelected();
            showExtrasState();
        });
        italicBox.addActionListener(e -> {
            fontChoice.italic = italicBox.isSelected();
            showExtrasState();
        });
        onResetToStandard(this::resetExtras);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.add(boldBox);
        row.add(italicBox);
        appendRow("style.dialog.fontstyle", row);
        if (outline != null) {
            appendRow("style.dialog.linewidth", outline.widthBox());
            appendRow("style.dialog.pattern", outline.patternBox());
            appendRow("style.dialog.sketchy", outline.sketchyBox());
        }
        showExtrasState();
    }

    private void resetExtras() {
        boldBox.setSelected(false);
        italicBox.setSelected(false);
        fontChoice.bold = false;
        fontChoice.italic = false;
        if (outline != null) {
            outline.showStandard();
        }
    }

    /** Tells the dialog whether the rows below the style show the standard, and shows the preview anew. */
    private void showExtrasState() {
        extrasChanged(!boldBox.isSelected() && !italicBox.isSelected() && (outline == null || outline.isStandard()));
    }

    /** Shows the dialog and waits for the user.
     * @return what the user has chosen, null if the user cancels */
    SketchStyleChoice chooseLook() {
        ElementStyleModel_V001 style = choose();
        return style == null ? null : new SketchStyleChoice(style, fontChoice.bold, fontChoice.italic, outlineChoice);
    }

    private static StandardColors standardColorsOf(AbstractShapeModel_V001 shape) {
        String fill = shape instanceof AbstractOutlinedShapeModel_V001 ? SketchDiagramStyle.SHAPE_FILL : null;
        return StandardColors.forStereotype(fill, null);
    }

    private static JCheckBox fontBox(String text, boolean isSelected, int fontStyle) {
        JCheckBox box = new JCheckBox(text, isSelected);
        box.setFont(box.getFont().deriveFont(fontStyle));
        return box;
    }
}
