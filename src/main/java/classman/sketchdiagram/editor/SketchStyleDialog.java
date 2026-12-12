package classman.sketchdiagram.editor;

import classman.common.editor.EditorTexts;
import classman.common.editor.ElementStyleDialog;
import classman.common.editor.StandardColors;
import classman.common.model.v001.ElementStyleModel_V001;
import classman.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.render.SketchDiagramRenderer;
import classman.sketchdiagram.render.SketchDiagramStyle;

import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.List;

/** The style dialog of the shapes of a sketch: the shared dialog, offering the parts of the style which all selected
 * shapes have, and below the font size a row with the check boxes for bold and italic, which are no part of the style
 * model. The preview shows the first selected shape. */
final class SketchStyleDialog extends ElementStyleDialog {
    private final ShapeFontChoice fontChoice;

    static SketchStyleDialog of(Component parent, ShapeFormatting formatting, ElementStyleModel_V001 start,
                                SketchDiagramRenderer renderer, List<String> changeSets, EditorTexts texts) {
        return new SketchStyleDialog(SwingUtilities.getWindowAncestor(parent), formatting, start, renderer, changeSets,
            texts, new ShapeFontChoice());
    }

    private SketchStyleDialog(Window owner, ShapeFormatting formatting, ElementStyleModel_V001 start,
                              SketchDiagramRenderer renderer, List<String> changeSets, EditorTexts texts,
                              ShapeFontChoice fontChoice) {
        super(owner, start, renderer.changePalette(), changeSets, texts, "style.dialog.title.shape",
            formatting.commonStyleProperties(), standardColorsOf(formatting.first()),
            (style, changeSet) -> SketchShapePreview.scene(renderer, formatting.first(), style, changeSet,
                fontChoice.boldOr(formatting.first().bold), fontChoice.italicOr(formatting.first().italic)));
        this.fontChoice = fontChoice;
        JCheckBox boldBox = fontBox(texts.get("menu.sketch.bold"), formatting.allBold(), Font.BOLD);
        JCheckBox italicBox = fontBox(texts.get("menu.sketch.italic"), formatting.allItalic(), Font.ITALIC);
        boldBox.addActionListener(e -> {
            fontChoice.bold = boldBox.isSelected();
            extrasChanged(areStandard(boldBox, italicBox));
        });
        italicBox.addActionListener(e -> {
            fontChoice.italic = italicBox.isSelected();
            extrasChanged(areStandard(boldBox, italicBox));
        });
        onResetToStandard(() -> {
            boldBox.setSelected(false);
            italicBox.setSelected(false);
            fontChoice.bold = false;
            fontChoice.italic = false;
        });
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.add(boldBox);
        row.add(italicBox);
        appendRow("style.dialog.fontstyle", row);
        extrasChanged(areStandard(boldBox, italicBox));
    }

    /** Shows the dialog and waits for the user.
     * @return what the user has chosen, null if the user cancels */
    SketchStyleChoice chooseLook() {
        ElementStyleModel_V001 style = choose();
        return style == null ? null : new SketchStyleChoice(style, fontChoice.bold, fontChoice.italic);
    }

    private static StandardColors standardColorsOf(AbstractShapeModel_V001 shape) {
        String fill = shape instanceof AbstractOutlinedShapeModel_V001 ? SketchDiagramStyle.SHAPE_FILL : null;
        return StandardColors.forStereotype(fill, null);
    }

    private static boolean areStandard(JCheckBox boldBox, JCheckBox italicBox) {
        return !boldBox.isSelected() && !italicBox.isSelected();
    }

    private static JCheckBox fontBox(String text, boolean isSelected, int fontStyle) {
        JCheckBox box = new JCheckBox(text, isSelected);
        box.setFont(box.getFont().deriveFont(fontStyle));
        return box;
    }
}
