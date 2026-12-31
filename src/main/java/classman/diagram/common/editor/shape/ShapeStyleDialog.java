package classman.diagram.common.editor.shape;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.ElementStyleDialog;
import classman.diagram.common.editor.StandardColors;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.common.model.v001.shape.AbstractOutlinedShapeModel_V001;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.shape.ShapeStyle;

import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.List;

/** The style dialog of free shapes (in a sketch, and boxes behind the parts of a class diagram): the shared dialog, offering the parts of the style which all selected
 * shapes have, below the font size a row with the check boxes for bold and italic, and, if a box or an ellipse is among
 * the shapes, the width and the pattern of the outline. These are no part of the style model. The preview shows the
 * first selected shape. */
public final class ShapeStyleDialog extends ElementStyleDialog {
    private final ShapeFontChoice fontChoice;
    private final OutlineChoice outlineChoice;
    private final JCheckBox boldBox;
    private final JCheckBox italicBox;
    private final OutlineControls outline;

    /** @param palette the colors of the change sets of the host
     * @param previewer lays out the shape of the preview in a diagram of the kind of the editor */
    public static ShapeStyleDialog of(Component parent, ShapeFormatting formatting, ElementStyleModel_V001 start,
                                      ChangePalette palette, ShapePreviewer previewer, List<String> changeSets,
                                      EditorTexts texts) {
        return new ShapeStyleDialog(SwingUtilities.getWindowAncestor(parent), formatting, start, palette, previewer,
            changeSets, texts, new ShapeFontChoice(), new OutlineChoice());
    }

    private ShapeStyleDialog(Window owner, ShapeFormatting formatting, ElementStyleModel_V001 start,
                             ChangePalette palette, ShapePreviewer previewer, List<String> changeSets,
                             EditorTexts texts, ShapeFontChoice fontChoice, OutlineChoice outlineChoice) {
        super(owner, start, palette, changeSets, texts, "style.dialog.title.shape",
            formatting.commonStyleProperties(), standardColorsOf(formatting.first()),
            (style, changeSet) -> previewer.sceneOf(ShapePreview.shapeFor(formatting.first(), style, changeSet,
                fontChoice.boldOr(formatting.first().bold), fontChoice.italicOr(formatting.first().italic),
                outlineChoice)));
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
    public ShapeStyleChoice chooseLook() {
        ElementStyleModel_V001 style = choose();
        return style == null ? null : new ShapeStyleChoice(style, fontChoice.bold, fontChoice.italic, outlineChoice);
    }

    private static StandardColors standardColorsOf(AbstractShapeModel_V001 shape) {
        String fill = shape instanceof AbstractOutlinedShapeModel_V001 ? ShapeStyle.SHAPE_FILL : null;
        return StandardColors.forStereotype(fill, null);
    }

    private static JCheckBox fontBox(String text, boolean isSelected, int fontStyle) {
        JCheckBox box = new JCheckBox(text, isSelected);
        box.setFont(box.getFont().deriveFont(fontStyle));
        return box;
    }
}
