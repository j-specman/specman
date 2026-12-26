package classman.model.v001.io;

import classman.common.model.v001.ChangeModel_V001;
import classman.common.model.v001.ChangeType_V001;
import classman.common.model.v001.TextChangeModel_V001;
import classman.model.v001.ClassmanModel_V001Parser.BackupTextContext;
import classman.model.v001.ClassmanModel_V001Parser.ChangeMarkContext;
import classman.model.v001.ClassmanModel_V001Parser.NameContext;
import classman.model.v001.ClassmanModel_V001Parser.TextChangeContext;
import classman.model.v001.ClassmanModel_V001Parser.WordOrStringContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.TerminalNode;

import static classman.common.model.v001.io.SourceText_V001.idText;
import static classman.common.model.v001.io.SourceText_V001.unquote;

/** The small parts of the model file which the readers of its sections have in common: names, IDs and change marks. */
final class ModelTexts_V001 {
    private ModelTexts_V001() {
    }

    static ClassmanModelParseException problem(Token at, String message) {
        return new ClassmanModelParseException("line " + at.getLine() + ":" + at.getCharPositionInLine() + " " + message);
    }

    static String id(Token elementId) {
        return idText(elementId);
    }

    static String id(TerminalNode elementId) {
        return elementId == null ? null : idText(elementId.getSymbol());
    }

    static String text(NameContext name) {
        return name.QUOTED_STRING() != null ? unquote(name.QUOTED_STRING().getText()) : name.getText();
    }

    static String text(WordOrStringContext wordOrString) {
        return wordOrString.word() != null ? wordOrString.word().getText()
            : unquote(wordOrString.QUOTED_STRING().getText());
    }

    static ChangeModel_V001 change(ChangeMarkContext changeMark) throws ClassmanModelParseException {
        if (changeMark == null) {
            return null;
        }
        String typeWord = changeMark.changeType.getText();
        ChangeType_V001 type = ChangeType_V001.fromKeyword(typeWord);
        if (type == null) {
            throw problem(changeMark.changeType.getStart(),
                "Unknown change type " + typeWord + ", expected added or removed.");
        }
        return new ChangeModel_V001(type, text(changeMark.changeSet));
    }

    static TextChangeModel_V001 textChange(TextChangeContext textChange) {
        if (textChange == null) {
            return null;
        }
        String backup = textChange.backup == null ? null : backupText(textChange.backup);
        return new TextChangeModel_V001(text(textChange.changeSet), backup);
    }

    private static String backupText(BackupTextContext backup) {
        return backup.wordOrString() != null ? text(backup.wordOrString()) : backup.getText();
    }
}
