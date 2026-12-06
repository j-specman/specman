package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.ChangeFrame;
import classman.common.render.ChangePalette;
import classman.common.render.SceneLine;
import classman.common.render.ScenePolygon;
import classman.common.render.SceneRectangle;
import classman.common.render.SceneText;
import classman.common.render.TextAnchor;
import classman.common.render.TextFont;
import classman.common.render.TextHighlighter;
import classman.common.render.TextMeasurer;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.FragmentOperator_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.common.render.DiagramStyle.PADDING_X;
import static classman.common.render.DiagramStyle.PADDING_Y;
import static classman.common.render.DiagramStyle.STROKE;
import static classman.common.render.DiagramStyle.STROKE_WIDTH;
import static classman.common.render.DiagramStyle.VEILED_STROKE;
import static classman.common.render.DiagramStyle.VEILED_TEXT;
import static classman.common.render.DiagramStyle.WHITE;
import static classman.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_MIN_HEIGHT;
import static classman.sequencediagram.render.SequenceDiagramStyle.PENTAGON_SLANT;
import static classman.sequencediagram.render.SequenceDiagramStyle.REMOVED_GLASS;

/**
 * Measures and draws the box of a combined fragment: the frame, the pentagon with the operator at its top left corner, a
 * dashed line between the operands and the guard of each operand in square brackets. The guard stands in the top left
 * corner of its operand, in the first operand right of the pentagon, or where the user has put it.
 */
final class FragmentLayouter {
    private final TextMeasurer measurer;
    private final TextFont font;
    private final ChangePalette palette;
    private final TextHighlighter highlighter;

    FragmentLayouter(TextMeasurer measurer, TextFont font, ChangePalette palette) {
        this.measurer = measurer;
        this.font = font;
        this.palette = palette;
        this.highlighter = new TextHighlighter(measurer, palette);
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
        return measurer.width(labelOf(fragment), false) + 2 * PADDING_X;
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
        return new FragmentArea(fragment, box, pentagon, depth, operands, labelTextArea(fragment, pentagon));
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

    /** Where the free text of the fragment stands in the pentagon, behind the operator: it is typed there. It has no
     * width if the fragment has no text. */
    private Rectangle2D.Double labelTextArea(FragmentModel_V001 fragment, Rectangle2D.Double pentagon) {
        double operatorWidth = measurer.width(fragment.operator.labelPrefix(fragment.text), false);
        double width = fragment.text == null ? 0 : measurer.width(fragment.text.replace('\n', ' '), false);
        return new Rectangle2D.Double(pentagon.x + PADDING_X + operatorWidth, pentagon.y + PADDING_Y, width,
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

    private String labelOf(FragmentModel_V001 fragment) {
        if (fragment.text == null) {
            return fragment.operator.keyword;
        }
        return fragment.operator.labelPrefix(fragment.text) + fragment.text.replace('\n', ' ');
    }

    private String guardTextOf(OperandModel_V001 operand) {
        return "[" + (operand.guard == null ? "" : operand.guard.replace('\n', ' ')) + "]";
    }

    /** The area of each operand which a change set added or removed in the pale color of the change set, and of each other
     * operand in the fill of the style, if it has one, drawn below everything else of the diagram. */
    List<AbstractSceneElement> background(FragmentArea area) {
        List<AbstractSceneElement> elements = new ArrayList<>();
        for (OperandArea operand : area.operands) {
            if (operand.operand.change != null) {
                elements.add(new SceneRectangle(operand.box.x, operand.box.y, operand.box.width, operand.box.height,
                    palette.pale(operand.operand.change.changeSet), null));
            }
            else if (area.fragment.style.fill != null) {
                elements.add(new SceneRectangle(operand.box.x, operand.box.y, operand.box.width, operand.box.height,
                    area.fragment.style.fill, null));
            }
        }
        return elements;
    }

    List<AbstractSceneElement> layout(FragmentArea area) {
        FragmentModel_V001 fragment = area.fragment;
        Rectangle2D.Double box = area.box;
        boolean isRemoved = fragment.isRemoved();
        String lineColor = isRemoved ? VEILED_STROKE : fragment.style.lineColor != null ? fragment.style.lineColor : STROKE;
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
        List<SceneText> texts = new ArrayList<>();
        List<SceneText> struck = new ArrayList<>();
        elements.add(pentagon(area, lineColor));
        SceneText label = text(labelOf(fragment), area.pentagon.x + PADDING_X, area.pentagon.y + PADDING_Y,
            textColor(fragment, isRemoved));
        texts.add(label);
        if (isRemoved) {
            struck.add(label);
        }
        for (OperandArea operand : area.operands) {
            if (operand.guardArea == null) {
                continue;
            }
            boolean isGuardRemoved = isRemoved || operand.operand.isRemoved();
            SceneText guard = text(guardTextOf(operand.operand), operand.guardArea.x, operand.guardArea.y,
                textColor(fragment, isGuardRemoved));
            elements.addAll(guardUnderlay(fragment, operand.operand, guard));
            texts.add(guard);
            if (isGuardRemoved) {
                struck.add(guard);
            }
        }
        elements.addAll(texts);
        elements.addAll(highlighter.strikes(struck));
        return elements;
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

    private ScenePolygon pentagon(FragmentArea area, String lineColor) {
        Rectangle2D.Double pentagon = area.pentagon;
        double[] xs = {pentagon.x, pentagon.getMaxX(), pentagon.getMaxX(), pentagon.getMaxX() - PENTAGON_SLANT, pentagon.x};
        double[] ys = {pentagon.y, pentagon.y, pentagon.getMaxY() - PENTAGON_SLANT, pentagon.getMaxY(), pentagon.getMaxY()};
        return new ScenePolygon(xs, ys, area.fragment.style.fill != null ? area.fragment.style.fill : WHITE, lineColor);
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

    /** @return the color of a text of the fragment: veiled if it is removed, else the one of the style, null if it has none */
    private static String textColor(FragmentModel_V001 fragment, boolean isRemoved) {
        return isRemoved ? VEILED_TEXT : fragment.style.textColor;
    }

    private SceneText text(String text, double x, double top, String color) {
        return new SceneText(x, top + measurer.ascent(), text, false, TextAnchor.START, measurer.width(text, false),
            color, font);
    }
}
