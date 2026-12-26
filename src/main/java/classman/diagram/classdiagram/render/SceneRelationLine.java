package classman.diagram.classdiagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.common.render.SceneConnectionLine;

import java.util.ArrayList;
import java.util.List;

/** The line a relation is drawn along with the marks at its ends, and the relation it belongs to. */
public class SceneRelationLine extends SceneConnectionLine {
    public final AbstractRelationModel_V001 relation;
    private final List<ScenePolyline> drawnLines;

    public SceneRelationLine(AbstractRelationModel_V001 relation, ScenePolyline line,
                             List<AbstractSceneElement> decorations) {
        this(relation, line, decorations, List.of(line));
    }

    private SceneRelationLine(AbstractRelationModel_V001 relation, ScenePolyline line,
                              List<AbstractSceneElement> decorations, List<ScenePolyline> drawnLines) {
        super(line, decorations);
        this.relation = relation;
        this.drawnLines = List.copyOf(drawnLines);
    }

    @Override
    public List<ScenePolyline> drawnLines() {
        return drawnLines;
    }

    /** @return the same relation line which is drawn as the given pieces, because other lines cross it */
    public SceneRelationLine withDrawnLines(List<ScenePolyline> pieces) {
        return new SceneRelationLine(relation, line, decorations, pieces);
    }

    @Override
    public SceneRelationLine withStrokeWidth(double width) {
        List<AbstractSceneElement> widerDecorations = new ArrayList<>();
        for (AbstractSceneElement decoration : decorations) {
            widerDecorations.add(widened(decoration, width));
        }
        ScenePolyline widerLine = line.withStrokeWidth(width).withRoundCorners();
        List<ScenePolyline> widerDrawnLines = new ArrayList<>();
        for (ScenePolyline piece : drawnLines) {
            widerDrawnLines.add(piece == line ? widerLine : piece.withStrokeWidth(width).withRoundCorners());
        }
        return new SceneRelationLine(relation, widerLine, widerDecorations, widerDrawnLines);
    }
}
