package classman.diagram.sketchdiagram.model.v001.rules;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Checks what the grammar can't: that IDs are unique and that a line is glued to a shape which exists. A shape is a
 * box, an ellipse, a text field, a closed line, or a link. */
public class SketchRuleChecker_V001 {

    /** @return the problems of the diagram in the order of its elements, empty if it is fine */
    public List<String> problems(SketchDiagramModel_V001 model) {
        List<AbstractElementModel_V001> elements = model.allElements();
        List<String> problems = new ArrayList<>(doubleIds(model, elements));
        Map<String, AbstractElementModel_V001> byId = new HashMap<>();
        for (AbstractElementModel_V001 element : elements) {
            if (element.id != null) {
                byId.put(element.id, element);
            }
        }
        for (AbstractElementModel_V001 element : elements) {
            if (element instanceof LineModel_V001 line) {
                problems.addAll(glueProblems(line, line.start, byId));
                problems.addAll(glueProblems(line, line.end, byId));
            }
        }
        return problems;
    }

    private List<String> doubleIds(SketchDiagramModel_V001 model, List<AbstractElementModel_V001> elements) {
        List<String> problems = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (model.id != null) {
            seen.add(model.id);
        }
        for (AbstractElementModel_V001 element : elements) {
            if (element.id != null && !seen.add(element.id)) {
                problems.add("The ID " + element.id + " is used twice.");
            }
        }
        return problems;
    }

    private List<String> glueProblems(LineModel_V001 line, LineEndModel_V001 end,
                                      Map<String, AbstractElementModel_V001> byId) {
        if (!end.isGlued()) {
            return List.of();
        }
        AbstractElementModel_V001 target = byId.get(end.shapeId);
        if (target == null) {
            return List.of(describe(line) + " is glued to " + end.shapeId + ", but no element has this ID.");
        }
        if (!isShape(target)) {
            return List.of(describe(line) + " is glued to " + end.shapeId + ", which is not a shape: only boxes,"
                + " ellipses, text fields, closed lines and links are.");
        }
        return List.of();
    }

    private boolean isShape(AbstractElementModel_V001 element) {
        return element instanceof AbstractShapeModel_V001 || element instanceof LinkModel_V001
            || element instanceof LineModel_V001 line && line.isClosed();
    }

    private String describe(LineModel_V001 line) {
        return line.id == null ? "A line" : "The line " + line.id;
    }
}
