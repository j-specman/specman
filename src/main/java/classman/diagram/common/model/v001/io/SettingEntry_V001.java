package classman.diagram.common.model.v001.io;

import org.antlr.v4.runtime.Token;

/** One entry of the settings { ... } of a diagram as the parser of a diagram kind found it: the word which names the
 * setting and its value, so that the shared reader can say what is wrong with it. */
public class SettingEntry_V001 {
    /** The word which names the setting, like zoom. */
    public final Token key;
    public final Token value;

    public SettingEntry_V001(Token key, Token value) {
        this.key = key;
        this.value = value;
    }
}
