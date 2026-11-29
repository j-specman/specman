package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.DiagramStyle;
import classman.common.render.ScenePolygon;
import classman.common.render.ScenePolyline;

import java.util.List;

import static classman.sequencediagram.render.SequenceDiagramStyle.ACTOR_ARM_REACH;
import static classman.sequencediagram.render.SequenceDiagramStyle.ACTOR_FIGURE_HEIGHT;
import static classman.sequencediagram.render.SequenceDiagramStyle.ACTOR_HEAD_RADIUS;

/** The figure of an actor: a round head, a body with arms, and two legs. It reaches from y = 0 down to
 * {@link SequenceDiagramStyle#ACTOR_FIGURE_HEIGHT}. */
final class ActorFigure {
    private static final int HEAD_CORNERS = 16;

    private ActorFigure() {
    }

    /** @param centerX the x of the middle of the figure
     * @param fill the color of the head
     * @param stroke the color of all lines */
    static List<AbstractSceneElement> at(double centerX, String fill, String stroke) {
        double neckY = 2 * ACTOR_HEAD_RADIUS;
        double hipY = neckY + (ACTOR_FIGURE_HEIGHT - neckY) / 2;
        double armsY = neckY + ACTOR_HEAD_RADIUS;
        return List.of(
            head(centerX, fill, stroke),
            line(stroke, new double[] {centerX, centerX}, new double[] {neckY, hipY}),
            line(stroke, new double[] {centerX - ACTOR_ARM_REACH, centerX + ACTOR_ARM_REACH}, new double[] {armsY, armsY}),
            line(stroke, new double[] {centerX - ACTOR_ARM_REACH, centerX, centerX + ACTOR_ARM_REACH},
                new double[] {ACTOR_FIGURE_HEIGHT, hipY, ACTOR_FIGURE_HEIGHT}));
    }

    private static ScenePolygon head(double centerX, String fill, String stroke) {
        double[] xs = new double[HEAD_CORNERS];
        double[] ys = new double[HEAD_CORNERS];
        for (int i = 0; i < HEAD_CORNERS; i++) {
            double angle = 2 * Math.PI * i / HEAD_CORNERS;
            xs[i] = centerX + ACTOR_HEAD_RADIUS * Math.cos(angle);
            ys[i] = ACTOR_HEAD_RADIUS + ACTOR_HEAD_RADIUS * Math.sin(angle);
        }
        return new ScenePolygon(xs, ys, fill, stroke);
    }

    private static ScenePolyline line(String stroke, double[] xs, double[] ys) {
        return new ScenePolyline(xs, ys, false, stroke, DiagramStyle.STROKE_WIDTH);
    }
}
