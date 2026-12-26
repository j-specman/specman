package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ChangeFrame;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.SceneVectorImage;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.StereotypeRow;
import classman.diagram.common.render.TextAnchor;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.render.TextHighlighter;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.PADDING_X;
import static classman.diagram.common.render.DiagramStyle.PADDING_Y;
import static classman.diagram.common.render.DiagramStyle.STROKE_WIDTH;
import static classman.diagram.common.render.DiagramStyle.WHITE;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_MIN_HEIGHT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.PENTAGON_SLANT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.REMOVED_GLASS;

/**
 * Measures and draws the box of a combined fragment: the frame, the pentagon with the operator at its top left corner, a
 * dashed line between the operands and the guard of each operand in square brackets. The guard stands in the top left
 * corner of its operand, in the first operand right of the pentagon, or where the user has put it.
 */
final class FragmentLayouter {
    private final TextMeasurer measurer;
    private final TextFont font;
    private final ChangePalette palette;
    private final StereotypeResolver stereotypes;
    private final TextHighlighter highlighter;

    /** @param stereotypes tells what a stereotype looks like which refers to a configuration of the host */
    FragmentLayouter(TextMeasurer measurer, TextFont font, ChangePalette palette, StereotypeResolver stereotypes) {
        this.measurer = measurer;
        this.font = font;
        this.palette = palette;
        this.stereotypes = stereotypes;
        this.highlighter = new TextHighlighter(measurer, palette);
    }

    private StereotypeLook lookOf(FragmentModel_V001 fragment) {
        return StereotypeRow.lookOf(fragment.stereotype, stereotypes);
    }

    private PentagonLabel pentagonLabelOf(FragmentModel_V001 fragment) {
        return PentagonLabel.of(fragment, lookOf(fragment), measurer);
    }

    private FragmentColors colorsOf(FragmentModel_V001 fragment) {
        return new FragmentColors(fragment, lookOf(fragment));
    }

    /** The height of the top of an operand, in which its guard stands and, in the first one, the pentagon. */
    double headerRowHeight() {
        return measurer.lineHeight() + 2 * PADDING_Y;
    }

    /** The least height of an operand: its header and room for a bar, so that an empty operand stays visible. An operand of
     * a fragment which may be flat is as high as its header. */
    double minOperandHeight(FragmentOperator_V001 operator) {
        return operator.mayBeFlat() ? headerRowHeight() : headerRowHeight() + ACTIVATION_MIN_HEIGHT;
    }

    /** The width of the pentagon, which the box is at least as wide as. */
    double pentagonWidth(FragmentModel_V001 fragment) {
        return pentagonLabelOf(fragment).width + 2 * PADDING_X;
    }

    /** @param operandTops where the operands start, from top to bottom
     * @param operandBottoms where they end */
    FragmentArea area(FragmentModel_V001 fragment, int depth, Rectangle2D.Double box, List<Double> operandTops,
                      List<Double> operandBottoms) {
        double pentagonWidth = pentagonWidth(fragment);
        Rectangle2D.Double pentagon = new Rectangle2D.Double(box.x, box.y, pentagonWidth, headerRowHeight());
        List<OperandArea> operands = new ArrayList<>();
        for (int i = 0; i < fragment.operands.size(); i++) {
            OperandModel_V001 operand = fragment.operands.get(i);
            Rectangle2D.Double operandBox = new Rectangle2D.Double(box.x, operandTops.get(i), box.width,
                operandBottoms.get(i) - operandTops.get(i));
            double minX = box.x + (i == 0 ? pentagonWidth : 0) + PADDING_X;
            operands.add(new OperandArea(operand, operandBox, operandBox.y + headerRowHeight(),
                guardArea(operand, operandBox, minX), guardTextArea(operand, operandBox, minX)));
        }
        PentagonLabel label = pentagonLabelOf(fragment);
        Rectangle2D.Double row = stereotypeRowArea(label, pentagon);
        return new FragmentArea(fragment, box, pentagon, depth, operands, labelTextArea(label, pentagon), row,
            stereotypeTextArea(row));
    }

    /** The area of the stereotype row with its angle brackets, null if there is none. */
    private Rectangle2D.Double stereotypeRowArea(PentagonLabel label, Rectangle2D.Double pentagon) {
        if (label.stereotypeRow == null) {
            return null;
        }
        return new Rectangle2D.Double(pentagon.x + PADDING_X, pentagon.y + PADDING_Y, label.stereotypeWidth,
            measurer.lineHeight());
    }

    /** The area of the text between the angle brackets of the stereotype row, which is where the user types it. */
    private Rectangle2D.Double stereotypeTextArea(Rectangle2D.Double row) {
        if (row == null) {
            return null;
        }
        double prefixWidth = measurer.width(StereotypeRow.PREFIX, false);
        double suffixWidth = measurer.width(StereotypeRow.SUFFIX, false);
        return new Rectangle2D.Double(row.x + prefixWidth, row.y, row.width - prefixWidth - suffixWidth, row.height);
    }

    /** Where the guard stands: in the corner, or at the percent of the operand box which the user chose, moved left if it
     * would stick out at the right and never left of minX, and inside of the box vertically. */
    private Rectangle2D.Double guardArea(OperandModel_V001 operand, Rectangle2D.Double box, double minX) {
        if (operand.guard == null && operand.guardChange == null) {
            return null;
        }
        return placedGuard(operand, box, minX);
    }

    /** Where the text between the square brackets stands, or would stand if the operand had a guard: the text of the guard
     * is typed there. */
    private Rectangle2D.Double guardTextArea(OperandModel_V001 operand, Rectangle2D.Double box, double minX) {
        Rectangle2D.Double whole = placedGuard(operand, box, minX);
        double opening = measurer.width("[", false);
        return new Rectangle2D.Double(whole.x + opening, whole.y, whole.width - opening - measurer.width("]", false),
            whole.height);
    }

    /** Where the free text of the fragment stands in the pentagon, behind the operator or the stereotype: it is typed
     * there. It has no width if the fragment has no text. */
    private Rectangle2D.Double labelTextArea(PentagonLabel label, Rectangle2D.Double pentagon) {
        return new Rectangle2D.Double(pentagon.x + PADDING_X + label.textOffset, pentagon.y + PADDING_Y, label.textWidth,
            measurer.lineHeight());
    }

    private Rectangle2D.Double placedGuard(OperandModel_V001 operand, Rectangle2D.Double box, double minX) {
        double width = measurer.width(guardTextOf(operand), false);
        double x = minX;
        double y = box.y + PADDING_Y;
        if (operand.guardPlace != null) {
            x = box.x + box.width * operand.guardPlace.xPercent / 100;
            y = box.y + box.height * operand.guardPlace.yPercent / 100;
        }
        x = Math.max(minX, Math.min(x, box.getMaxX() - PADDING_X - width));
        y = Math.max(box.y, Math.min(y, box.getMaxY() - measurer.lineHeight()));
        return new Rectangle2D.Double(x, y, width, measurer.lineHeight());
    }

    private String guardTextOf(OperandModel_V001 operand) {
        return "[" + (operand.guard == null ? "" : operand.guard.replace('\n', ' ')) + "]";
    }

    /** The area of each operand which a change set added or removed in the pale color of the change set, and of each other
     * operand in the fill of the style, if it has one, drawn below everything else of the diagram. */
    List<AbstractSceneElement> background(FragmentArea area) {
        List<AbstractSceneElement> elements = new ArrayList<>();
        String fill = colorsOf(area.fragment).fill;
        for (OperandArea operand : area.operands) {
            if (operand.operand.change != null) {
                elements.add(new SceneRectangle(operand.box.x, operand.box.y, operand.box.width, operand.box.height,
                    palette.pale(operand.operand.change.changeSet), null));
            }
            else if (fill != null) {
                elements.add(new SceneRectangle(operand.box.x, operand.box.y, operand.box.width, operand.box.height,
                    fill, null));
            }
        }
        return elements;
    }

    List<AbstractSceneElement> layout(FragmentArea area) {
        FragmentModel_V001 fragment = area.fragment;
        Rectangle2D.Double box = area.box;
        boolean isRemoved = fragment.isRemoved();
        FragmentColors colors = colorsOf(fragment);
        String lineColor = colors.line;
        List<AbstractSceneElement> elements = new ArrayList<>();
        if (fragment.change != null) {
            elements.add(ChangeFrame.around(box.width, box.height, palette.strong(fragment.change.changeSet))
                .translated(box.x, box.y));
        }
        elements.add(new SceneRectangle(box.x, box.y, box.width, box.height, null, lineColor));
        for (int i = 1; i < area.operands.size(); i++) {
            double y = area.operands.get(i).box.y;
            elements.add(new SceneLine(box.x, y, box.getMaxX(), y, true, lineColor, STROKE_WIDTH));
        }
        PentagonLabel label = pentagonLabelOf(fragment);
        List<SceneText> labelTexts = labelTexts(area, label, colors);
        List<SceneText> row = label.stereotypeRow == null ? List.of() : labelTexts.subList(0, 1);
        SceneVectorImage icon = label.icon == null ? null : new SceneVectorImage(
            area.pentagon.x + PADDING_X + label.iconOffset, area.pentagon.y + PADDING_Y, label.iconSize, label.iconSize,
            label.icon);
        elements.add(pentagon(area, colors));
        if (fragment.change == null) {
            elements.addAll(stereotypeMarks(fragment, row, icon));
        }
        if (icon != null) {
            elements.add(icon);
        }
        List<SceneText> texts = new ArrayList<>(labelTexts);
        List<SceneText> struck = new ArrayList<>();
        if (isRemoved) {
            struck.addAll(labelTexts);
        }
        for (OperandArea operand : area.operands) {
            if (operand.guardArea == null) {
                continue;
            }
            boolean isGuardRemoved = isRemoved || operand.operand.isRemoved();
            SceneText guard = text(guardTextOf(operand.operand), operand.guardArea.x, operand.guardArea.y,
                colors.textColor(isGuardRemoved), false);
            elements.addAll(guardUnderlay(fragment, operand.operand, guard));
            texts.add(guard);
            if (isGuardRemoved) {
                struck.add(guard);
            }
        }
        elements.addAll(texts);
        elements.addAll(highlighter.strikes(struck));
        if (fragment.change == null) {
            elements.addAll(stereotypeStrikes(fragment, row, icon));
        }
        return elements;
    }

    /** The stereotype row, then the text of the fragment, in the pentagon. */
    private List<SceneText> labelTexts(FragmentArea area, PentagonLabel label, FragmentColors colors) {
        double left = area.pentagon.x + PADDING_X;
        double top = area.pentagon.y + PADDING_Y;
        List<SceneText> texts = new ArrayList<>();
        if (label.stereotypeRow != null) {
            texts.add(text(label.stereotypeRow, left, top, colors.text, false));
        }
        if (label.name != null) {
            texts.add(text(label.name, left + label.nameOffset, top, colors.text, true));
        }
        return texts;
    }

    /** What marks a stereotype which a change set added or changed, below the row and the icon. */
    private List<AbstractSceneElement> stereotypeMarks(FragmentModel_V001 fragment, List<SceneText> row,
                                                       SceneVectorImage icon) {
        List<AbstractSceneElement> marks = new ArrayList<>(StereotypeRow.backgrounds(highlighter,
            fragment.stereotypeElementChange, fragment.stereotypeChange, row));
        if (icon != null) {
            marks.addAll(StereotypeRow.iconBackgrounds(palette, fragment.stereotypeElementChange,
                fragment.stereotypeChange, icon));
        }
        return marks;
    }

    /** The lines through a stereotype which a change set removed. */
    private List<AbstractSceneElement> stereotypeStrikes(FragmentModel_V001 fragment, List<SceneText> row,
                                                         SceneVectorImage icon) {
        List<AbstractSceneElement> strikes = new ArrayList<>(
            StereotypeRow.strikes(highlighter, fragment.stereotypeElementChange, row));
        if (icon != null) {
            strikes.addAll(StereotypeRow.iconStrikes(fragment.stereotypeElementChange, icon));
        }
        return strikes;
    }

    /** The glass over everything which a removed fragment or removed operand holds, to be drawn after all fragments: it
     * lies over the bars, the arrows and the fragments inside, and also over the lines and texts of the fragment itself,
     * but not over its frame, which stands outside. */
    List<AbstractSceneElement> glass(FragmentArea area) {
        List<AbstractSceneElement> glass = new ArrayList<>();
        if (area.fragment.isRemoved()) {
            glass.add(glassOver(area.box));
            return glass;
        }
        for (OperandArea operand : area.operands) {
            if (operand.operand.isRemoved()) {
                glass.add(glassOver(operand.box));
            }
        }
        return glass;
    }

    private SceneRectangle glassOver(Rectangle2D.Double box) {
        return new SceneRectangle(box.x, box.y, box.width, box.height, REMOVED_GLASS, null);
    }

    private ScenePolygon pentagon(FragmentArea area, FragmentColors colors) {
        Rectangle2D.Double pentagon = area.pentagon;
        double[] xs = {pentagon.x, pentagon.getMaxX(), pentagon.getMaxX(), pentagon.getMaxX() - PENTAGON_SLANT, pentagon.x};
        double[] ys = {pentagon.y, pentagon.y, pentagon.getMaxY() - PENTAGON_SLANT, pentagon.getMaxY(), pentagon.getMaxY()};
        return new ScenePolygon(xs, ys, colors.fill != null ? colors.fill : WHITE, colors.line);
    }

    /** What goes below the guard: the color of its operand if that is added or removed, else the marks of a changed text.
     * Nothing for the guard of an operand of a fragment which is added or removed, whose own mark says it all. */
    private List<AbstractSceneElement> guardUnderlay(FragmentModel_V001 fragment, OperandModel_V001 operand,
                                                     SceneText guard) {
        if (operand.change != null) {
            return new ArrayList<>(highlighter.wholeHighlights(operand.change.changeSet, List.of(guard)));
        }
        if (fragment.change == null) {
            return new ArrayList<>(highlighter.changeHighlights(operand.guardChange, operand.guard, List.of(guard)));
        }
        return new ArrayList<>();
    }

    private SceneText text(String text, double x, double top, String color, boolean bold) {
        return new SceneText(x, top + measurer.ascent(), text, bold, TextAnchor.START, measurer.width(text, bold),
            color, font);
    }
}
