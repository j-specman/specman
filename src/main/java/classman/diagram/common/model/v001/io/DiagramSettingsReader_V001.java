package classman.diagram.common.model.v001.io;

import classman.diagram.common.model.v001.DiagramSettingsModel_V001;
import org.antlr.v4.runtime.Token;

import java.util.List;
import java.util.function.Function;

/** Turns the entries of the settings { ... } of a diagram into its settings and checks what the grammars leave open.
 * Each form finds the entries in its own parse tree and says with the exception it wants to throw how a problem is
 * reported.
 * @param <E> the parse exception of the form */
public class DiagramSettingsReader_V001<E extends Exception> {
    private static final String ZOOM = "zoom";
    private static final String GRID = "grid";

    private final Function<String, E> problems;

    /** @param problems makes the exception for a message */
    public DiagramSettingsReader_V001(Function<String, E> problems) {
        this.problems = problems;
    }

    /** @return the settings, empty if there are no entries
     * @throws E if a setting stands twice or its value is not allowed: the zoom and the grid are numbers from 1 on */
    public DiagramSettingsModel_V001 read(List<SettingEntry_V001> entries) throws E {
        DiagramSettingsModel_V001 settings = new DiagramSettingsModel_V001();
        for (SettingEntry_V001 entry : entries) {
            if (ZOOM.equals(entry.key.getText())) {
                if (settings.zoom != null) {
                    throw problem(entry.key, "The settings have \"zoom\" twice.");
                }
                settings.zoom = zoom(entry.value);
            }
            else if (GRID.equals(entry.key.getText())) {
                if (settings.grid != null) {
                    throw problem(entry.key, "The settings have \"grid\" twice.");
                }
                settings.grid = grid(entry.value);
            }
        }
        return settings;
    }

    private int zoom(Token number) throws E {
        int percent;
        try {
            percent = Integer.parseInt(number.getText());
        }
        catch (NumberFormatException tooLarge) {
            throw problem(number, "The zoom " + number.getText() + " is too large.");
        }
        if (percent < 1) {
            throw problem(number, "The zoom must be at least 1.");
        }
        return percent;
    }

    private int grid(Token number) throws E {
        int width;
        try {
            width = Integer.parseInt(number.getText());
        }
        catch (NumberFormatException tooLarge) {
            throw problem(number, "The grid " + number.getText() + " is too large.");
        }
        if (width < 1) {
            throw problem(number, "The grid must be at least 1.");
        }
        return width;
    }

    private E problem(Token at, String message) {
        return problems.apply("line " + at.getLine() + ":" + at.getCharPositionInLine() + " " + message);
    }
}
