grammar SketchDiagram_V001;
// ============================================================
// Classman sketch diagram text format, version 001 (draft) — maps 1:1 to SketchDiagramModel_V001
//
// First line of a file: JSON envelope comment, skipped like any comment, read separately:
//   // {"classmanVersion":"0.1","modelType":"SketchDiagramModel_V001"}
// The first word of a source, sketchdiagram, tells which grammar reads it. The envelope is
// information about the version only.
//
// The diagram may have a name and an ID, both optional and in this order:  sketchdiagram "Name" (0a1b2c3d) { ... }
//
// Names: unquoted if made of letters, digits, '_' and '-' or '/' between letters, else in double quotes.
// Keywords can't be unquoted diagram names.
//
// A free drawing of boxes, ellipses, text fields and lines, see specifications/classman/sketch-diagram-concept.adoc:
//
//   sketchdiagram "Gesture" (a1b2c3d4) {
//     settings {
//       grid=10
//       zoom=150
//     }
//     box (b1b1b1b1) at(40, 30) size(120, 60) radius=12 align(center, middle) bold "Save"
//     ellipse (e1e1e1e1) at(200, 30) size(80, 60) style(fill="#fff2b3") line(width=2, dashed) "OK"
//     text (d1d1d1d1) at(40, 120) width=160 italic "Hint"
//     text (d2d2d2d2) at(40, 160) size(160, 60) align(left, bottom) "With a minimum height"
//     line (a0a0a0a1) from b1b1b1b1@25% via (180, 60) to e1e1e1e1 arrows(end) line(width=2, dotted)
//     line from (10, 200) via (50, 200) (30, 240) to (10, 200) style(fill="#ffe0e0")
//     group (9f9f9f9f) {
//       box at(0, 300) size(30, 30)
//       box at(40, 300) size(30, 30)
//     }
//   }
//
// Rules the renderer applies, not expressed in the grammar:
//   * The order of the elements in the source is the z-order: the last one is drawn on top. A group takes the place of
//     its first member and is drawn as a whole, its members in their order.
//   * Coordinates are absolute pixels of the diagram. at(x, y) is the top left corner of a box, ellipse or text field.
//     A group has no place of its own, it is the sum of its members.
//   * size(w, h) is a minimum: the width stays, and if the text needs more height the element grows downwards. width=N
//     alone has no minimum height. In an ellipse the text lies in the inscribed rectangle.
//   * settings { grid=N zoom=N } comes first and holds what the editor wants to remember about the diagram, each entry
//     once and optional. grid is the grid of the editor in pixels; without it there is no grid. zoom is the zoom of the
//     editor in percent when it was closed last; without it the editor uses the zoom it had last. The renderer ignores
//     the settings.
//   * A text is wrapped at blanks at the width of the element, \n in the string is a fixed line break. One style for the
//     whole text of an element. Without align(...) a box and an ellipse center their text, a text field starts it at the
//     top left corner. bold and italic apply to the whole text.
//   * radius=N is the corner radius of a box in pixels, a larger radius than half a side is cut to half.
//   * style(...) is the shared style of the other kinds: fill, textcolor, linecolor, font, fontsize. A text field has no
//     linecolor, a line has only fill (for a closed line) and linecolor.
//   * line(width=N, dashed, sketchy) is the outline of a box or ellipse and the line itself of a line: dashed or dotted, and
//     sketchy for a hand-drawn look. Without it the
//     line is solid and one pixel wide. A text field has no outline.
//   * A line (the element keyword and the line(...) of an outline are the same word) goes from its start over its
//     waypoints to its end. An end is a free point (x, y) or glued to a shape by its ID: b1b1b1b1 glues it to the middle
//     (the line ends where it crosses the border on its way to the middle), b1b1b1b1@25% to the point at 25 percent of the
//     circumference of the shape, see the concept for where the count starts. A shape is a box, an ellipse, a text field
//     or a closed line. A free start and end which are equal, with at least two waypoints, close the line: it can have a
//     fill then.
//   * arrows(start, end) says at which ends of a line an arrowhead is drawn: an open one (two strokes) if the end is named
//     alone, arrows(start=filled, end=hollow) names the kind: open, filled (a solid triangle) or hollow (a triangle with a
//     white inside). No arrows(...) or an end which is not named: no arrowhead. The size follows the kind, small or large
//     (medium is the standard and is read, but not written): arrows(start=hollow large, end small).
//   * IDs are optional, except that a shape or link which a line is glued to needs one. A change mark change(added, yellow) or
//     change(removed, blue) follows the ID of every element.
//   * A link is an icon with a name below it which leads somewhere else, written as in the other diagram forms:
//     link (c1c1c1c1) at(40, 30) <<sequencediagram>> "classman://#bbbbbbbb,Konto eroeffnen". The URL is a string, its place
//     is required, the stereotype (classdiagram, sequencediagram, sketchdiagram, no ID) gives the icon of a link to a
//     diagram of this document, whose name is the one in the URL. Any other URL has the name behind it as a string:
//     link at(300, 30) "http://example.org" "Example". A line is glued to a link by its ID, as to an icon:
//     line from c1c1c1c1@25% to b1b1b1b1.
//   * A text change mark was(yellow, "old text") follows the text it belongs to: the diagram name and the text of a box,
//     ellipse or text field. Same rules as in ClassDiagram_V001.g4. A removed text stays as an empty string with the mark.
//   * Strings are in double quotes. Escapes as in ClassDiagram_V001.g4.
//
// The rules for names, strings, IDs and change marks are the same as in ClassDiagram_V001.g4 on purpose: each
// grammar is complete on its own, so the shared core is repeated here and not imported.
// ============================================================

// ============================================================
// Parser rules
// ============================================================

sketchDiagram
    : SKETCHDIAGRAM (diagramName nameChange=textChange?)? diagramId=ELEMENT_ID? LBRACE settingsSpec? element* RBRACE EOF
    ;

diagramName
    : NAME
    | HEX_ID
    | QUOTED_STRING
    ;

// Settings of the diagram which belong to the editor and not to the picture: optional, and the renderer ignores them.
settingsSpec
    : SETTINGS LBRACE settingEntry* RBRACE
    ;

// The settings of a sketch diagram: the settings of the other diagram kinds and the grid of the editor.
settingEntry
    : ZOOM EQUALS NUMBER
    | GRID EQUALS NUMBER
    ;

element
    : box
    | ellipse
    | textField
    | icon
    | link
    | lineElement
    | group
    ;

// ------------------------------------------------------------ shapes

// Fixed order: place, size, the look of the text, the look of the shape, the text. The text is optional: an empty box is
// a box.
box
    : BOX shapeHead radiusSpec? textLook styleSpec? outlineSpec? shapeText?
    ;

ellipse
    : ELLIPSE shapeHead textLook styleSpec? outlineSpec? shapeText?
    ;

// A text field has no outline.
textField
    : TEXT shapeHead textLook styleSpec? shapeText?
    ;

// An icon is the picture of a configuration of the host (a meta tag with an icon), named by the string. It has a size. It can be
// paler than its picture: opacity=40 keeps 40 percent of its colors. The ID behind the name is the one of the stereotype of
// the profile of a model file whose icon it shows, so that a rename in the profile doesn't break the icon: "Save" (7b2f90c1).
// The editor and Specman only know the name, see StereotypeTranslation.
icon
    : ICON shapeHead opacitySpec? QUOTED_STRING stereotypeId=ELEMENT_ID?
    ;

// How many percent of its colors an icon keeps, 100 if it says nothing.
opacitySpec
    : OPACITY EQUALS NUMBER
    ;

shapeHead
    : ELEMENT_ID? changeMark? placeSpec extentSpec
    ;

shapeText
    : QUOTED_STRING textChange?
    ;

placeSpec
    : AT LPAREN NUMBER COMMA NUMBER RPAREN
    ;

// size(120, 60) is the minimum size, width=160 only the width, the height is then the one of the text.
extentSpec
    : sizeSpec
    | widthSpec
    ;

sizeSpec
    : SIZE LPAREN NUMBER COMMA NUMBER RPAREN
    ;

widthSpec
    : WIDTH EQUALS NUMBER
    ;

radiusSpec
    : RADIUS EQUALS NUMBER
    ;

textLook
    : alignSpec? BOLD? ITALIC?
    ;

alignSpec
    : ALIGN LPAREN horizontal=(LEFT | CENTER | RIGHT) COMMA vertical=(TOP | MIDDLE | BOTTOM) RPAREN
    ;

// The look which is shared with the other kinds. A color is a string "#rrggbb" or "#rrggbbaa", the font a word, the font
// size a number, which the parser checks. Each entry may stand once.
styleSpec
    : STYLE LPAREN styleEntry (COMMA styleEntry)* RPAREN
    ;

styleEntry
    : colorKey=(FILL | TEXTCOLOR | LINECOLOR) EQUALS QUOTED_STRING
    | FONT EQUALS word
    | FONTSIZE EQUALS NUMBER
    ;

// line(width=2, dashed, sketchy): the width in pixels, the pattern and the hand-drawn look. Each may stand once, dashed
// and dotted exclude each other.
outlineSpec
    : LINE_WORD LPAREN outlineEntry (COMMA outlineEntry)* RPAREN
    ;

outlineEntry
    : WIDTH EQUALS NUMBER
    | DASHED
    | DOTTED
    | SKETCHY
    ;

// ------------------------------------------------------------ links

// A link to another place, shown as an icon with a name below it. The URL is a string, because // starts a comment.
// "classman://#0a1b2c3d,Name" leads to the diagram of this document with that ID, and the stereotype (classdiagram,
// sequencediagram or sketchdiagram, written by its name without ID) gives the icon of its kind. The name of such a link
// is the one in the URL; the string behind the URL is the name of every other link. The place is required.
link
    : LINK linkId=ELEMENT_ID? changeMark? placeSpec STEREOTYPE? linkUrl=QUOTED_STRING linkName=QUOTED_STRING?
    ;

// ------------------------------------------------------------ lines

// A line or polyline: from the start over the waypoints to the end.
lineElement
    : LINE_WORD ELEMENT_ID? changeMark? FROM startEnd=lineEnd viaSpec? TO endEnd=lineEnd arrowsSpec? styleSpec? outlineSpec?
    ;

// A free point, a point glued at a percent of the circumference of a shape, or glued to the middle of a shape.
lineEnd
    : waypoint
    | linePoint
    | HEX_ID
    ;

viaSpec
    : VIA waypoint+
    ;

arrowsSpec
    : ARROWS LPAREN arrowEnd (COMMA arrowEnd)* RPAREN
    ;

arrowEnd
    : (START | END) (EQUALS arrowKind)? arrowSize?
    ;

arrowSize
    : SMALL | MEDIUM | LARGE
    ;

arrowKind
    : OPEN | FILLED | HOLLOW
    ;

linePoint
    : HEX_ID AT_SIGN NUMBER PERCENT
    ;

waypoint
    : LPAREN NUMBER COMMA NUMBER RPAREN
    ;

// ------------------------------------------------------------ groups

// Elements which move together. Groups can be nested.
group
    : GROUP ELEMENT_ID? changeMark? LBRACE element* RBRACE
    ;

// ------------------------------------------------------------ marks and words

changeMark
    : CHANGE LPAREN changeType=word COMMA changeSet=wordOrString RPAREN
    ;

// was(yellow, Old): the text in front of the mark is the new one, Old the text before. The backup is optional.
// A bare number, range or star is accepted as the backup because the writer writes them bare.
textChange
    : WAS LPAREN changeSet=wordOrString (COMMA backup=backupText)? RPAREN
    ;

backupText
    : wordOrString
    | bareMultiplicity
    ;

bareMultiplicity
    : NUMBER (DOTDOT (NUMBER | STAR))?
    | STAR
    ;

wordOrString
    : word
    | QUOTED_STRING
    ;

// A plain word, including the keywords: they are only reserved where a diagram name is expected.
word
    : plainWord
    | CHANGE
    | WAS
    ;

plainWord
    : NAME
    | HEX_ID
    | SKETCHDIAGRAM | GRID | SETTINGS | ZOOM | BOX | ELLIPSE | TEXT | LINE_WORD | ICON | LINK | GROUP | SIZE | RADIUS | OPACITY | ALIGN | CENTER | MIDDLE | BOLD | ITALIC
    | FROM | VIA | TO | ARROWS | START | END | OPEN | FILLED | HOLLOW | SMALL | MEDIUM | LARGE | DASHED | DOTTED | SKETCHY
    | TOP | RIGHT | BOTTOM | LEFT | AT | WIDTH
    | STYLE | FILL | TEXTCOLOR | LINECOLOR | FONT | FONTSIZE
    ;

// ============================================================
// Lexer rules
// ============================================================

SKETCHDIAGRAM : 'sketchdiagram' ;
GRID         : 'grid' ;
SETTINGS     : 'settings' ;
ZOOM         : 'zoom' ;
BOX          : 'box' ;
ELLIPSE      : 'ellipse' ;
TEXT         : 'text' ;
LINE_WORD    : 'line' ;
GROUP        : 'group' ;
SIZE         : 'size' ;
RADIUS       : 'radius' ;
OPACITY      : 'opacity' ;
ALIGN        : 'align' ;
CENTER       : 'center' ;
MIDDLE       : 'middle' ;
BOLD         : 'bold' ;
ITALIC       : 'italic' ;
FROM         : 'from' ;
VIA          : 'via' ;
TO           : 'to' ;
ARROWS       : 'arrows' ;
START        : 'start' ;
END          : 'end' ;
OPEN         : 'open' ;
FILLED       : 'filled' ;
HOLLOW       : 'hollow' ;
SMALL        : 'small' ;
MEDIUM       : 'medium' ;
LARGE        : 'large' ;
DASHED       : 'dashed' ;
DOTTED       : 'dotted' ;
SKETCHY      : 'sketchy' ;
ICON         : 'icon' ;
LINK         : 'link' ;
TOP          : 'top' ;
RIGHT        : 'right' ;
BOTTOM       : 'bottom' ;
LEFT         : 'left' ;
WAS          : 'was' ;
CHANGE       : 'change' ;
AT           : 'at' ;
WIDTH        : 'width' ;
STYLE       : 'style' ;
FILL         : 'fill' ;
TEXTCOLOR    : 'textcolor' ;
LINECOLOR    : 'linecolor' ;
FONT         : 'font' ;
FONTSIZE     : 'fontsize' ;

AT_SIGN      : '@' ;
PERCENT      : '%' ;
DOTDOT       : '..' ;
STAR         : '*' ;
COMMA        : ',' ;
EQUALS       : '=' ;
LPAREN      : '(' ;
RPAREN       : ')' ;
LBRACE       : '{' ;
RBRACE       : '}' ;

// <<Entity>>
STEREOTYPE   : '<<' ~[>\r\n]+ '>>' ;

// Element ID: 8 lower-case hex characters in parentheses, like Specman step IDs, e.g. (04de91aa).
ELEMENT_ID   : '(' HEX HEX HEX HEX HEX HEX HEX HEX ')' ;

// Reference to the ID of an element, without parentheses. Defined before NUMBER and NAME so that it wins over
// them when a word of exactly 8 hex characters is read. Where a name or word is expected the parser accepts it
// as one (rules diagramName, word), so such a word still works as a diagram name.
HEX_ID       : HEX HEX HEX HEX HEX HEX HEX HEX ;

// Signed integer: coordinates, sizes and the numbers of a bare backup text.
NUMBER       : '-'? [0-9]+ ;

NAME         : [\p{L}_] [\p{L}\p{N}_]* (('-' | '/') [\p{L}\p{N}_]+)* ;

// Names, types and texts with spaces. A quote or backslash inside is escaped by a backslash.
// A backtick can't be written as it is, see the escapes in ClassDiagram_V001.g4.
QUOTED_STRING : '"' ( ~["\\`] | '\\' . )* '"' ;

WS           : [ \t\r\n]+ -> skip ;
LINE_COMMENT : '//' ~[\r\n]* -> skip ;

fragment HEX : [0-9a-f] ;
