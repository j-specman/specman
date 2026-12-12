package classman.sketchdiagram.editor;

import classman.common.editor.EditorTexts;
import classman.common.editor.ElementStyleDialog;
import classman.common.editor.StandardColors;
import classman.common.model.v001.ElementStyleModel_V001;
import classman.sketchdiagram.model.v001.Arrowhead_V001;
import classman.sketchdiagram.render.SketchDiagramRenderer;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Window;
import java.util.List;

/** The style dialog of the lines of a sketch: the shared dialog with the color of the line and, for closed lines, the
 * fill, and below them a row with the arrowhead at the start and the one at the end, the width and the pattern of the
 * line, which are no part of the style model. The preview shows the first selected line. */
final class SketchLineDialog extends ElementStyleDialog {
    private final LineLookChoice look;
    private final JComboBox<Arrowhead_V001> startBox;
    private final JComboBox<Arrowhead_V001> endBox;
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
        this.startBox = arrowheadBox(texts, formatting.first().startArrowhead, true);
        this.endBox = arrowheadBox(texts, formatting.first().endArrowhead, false);
        this.outline = new OutlineControls(texts, formatting.first().outline, look.outline, this::showLookState);
        startBox.addActionListener(e -> {
            look.startArrowhead = (Arrowhead_V001) startBox.getSelectedItem();
            showLookState();
        });
        endBox.addActionListener(e -> {
            look.endArrowhead = (Arrowhead_V001) endBox.getSelectedItem();
            showLookState();
        });
        onResetToStandard(() -> {
            startBox.setSelectedItem(Arrowhead_V001.NONE);
            endBox.setSelectedItem(Arrowhead_V001.NONE);
            outline.showStandard();
        });
        FormLayout endsLayout = new FormLayout("fill:pref:grow, 6px, fill:pref:grow", "fill:pref");
        endsLayout.setColumnGroups(new int[][] {{1, 3}});
        JPanel ends = new JPanel(endsLayout);
        ends.add(startBox, CC.xy(1, 1));
        ends.add(endBox, CC.xy(3, 1));
        appendRow("style.dialog.arrow.ends", ends);
        appendRow("style.dialog.linewidth", outline.widthBox());
        appendRow("style.dialog.pattern", outline.patternBox());
        showLookState();
    }

    /** Shows the dialog and waits for the user.
     * @return what the user has chosen, null if the user cancels */
    SketchLineChoice chooseLook() {
        ElementStyleModel_V001 style = choose();
        return style == null ? null : new SketchLineChoice(style, look);
    }

    /** A choice of the four arrowheads, each shown with a picture of it; the name is the tooltip. */
    private static JComboBox<Arrowhead_V001> arrowheadBox(EditorTexts texts, Arrowhead_V001 shown, boolean isAtStart) {
        JComboBox<Arrowhead_V001> box = new JComboBox<>(Arrowhead_V001.values());
        box.setSelectedItem(shown);
        DefaultListCellRenderer base = new DefaultListCellRenderer();
        box.setRenderer((list, value, index, selected, focus) -> {
            JLabel label = (JLabel) base.getListCellRendererComponent(list, value, index, selected, focus);
            label.setText(null);
            label.setToolTipText(texts.get("style.dialog.arrowhead." + value.keyword()));
            label.setIcon(new ArrowheadIcon(value, isAtStart));
            return label;
        });
        return box;
    }

    /** Tells the dialog whether the rows of the look show the standard, and shows the preview anew. */
    private void showLookState() {
        extrasChanged(startBox.getSelectedItem() == Arrowhead_V001.NONE && endBox.getSelectedItem() == Arrowhead_V001.NONE
            && outline.isStandard());
    }
}
