grammar ClassmanModel_V001;
// ============================================================
// Classman model file (.clm), version 001 (draft): the master grammar. DRAFT FOR REVIEW, see
// specifications/classman/classman-standalone-brainstorming.adoc for the concept behind it.
//
// First line of a file: JSON envelope comment, skipped like any comment, read separately:
//   // {"classmanVersion":"0.1","modelType":"ClassmanModel_V001"}
//
// A file has an optional settings block and then four sections in this fixed order, each starts with a marker on a line of
// its own:
//   === PROFILE ===   stereotypes with their tagged value keys (the counterpart of the meta tag configurations in Specman)
//   === MODEL ===     packages, classes, interfaces, enums and relations, flat, one element after the other
//   === DIAGRAMS ===  one envelope per diagram, the diagram source is the content between two backticks
//   === APPENDIX ===  reserved, optional, no content defined yet
// The markers are real tokens and not comments, so that nobody deletes them as one. They are the anchors for grep and
// sed with which an agent reads only the part of the file which it needs, e.g. everything up to === DIAGRAMS ===.
// A deleted marker is a parse error, which the sanitizer reports. The grammar can't say that a marker or a head line
// stands in column 0, the serializer always writes the canonical form and a format contract test checks it.
//
// Packages are not nested in the text. A package is an element of its own, and  in <id>  behind the head of a package,
// class, interface, enum or diagram names the package it lies in. Without it the element lies directly under the root.
//   package Core (22220000) in 11110000
//   class Kunde (04de91aa) in 22220000 <<Entity>> (7b2f90c1) { ... }
// A package which is folded in the model tree has  collapsed  at the end of its head, an unfolded one has nothing.
//   package Core (22220000) in 11110000 collapsed
//
// A diagram is an envelope. Its content is a single token for this grammar and is read in a second pass by the grammar
// of its kind, which the kind in the head names. ID, kind and name stand in this order, so that a grep for
// ^diagram (04de91aa) finds the diagram without knowing its kind, and a new kind never changes this grammar:
//   diagram (aaaaaaaa) classdiagram "Kundenübersicht" in 22220000 `
//   ... source of the diagram ...
//   `
// ID and name stand in the content too, because the source is a complete diagram source which can be read without the
// envelope (.cld, embedded in a Specman model). The ID in the head is the one that counts, the sanitizer adjusts the
// content to it. The content can't contain a backtick (see ClassDiagram_V001 for the escape), so a line with a single
// backtick is always the end of a diagram.
//
// The rules of classes, attributes, methods, stereotypes, tagged values, multiplicities and changes are spelled the same
// as in ClassDiagram_V001.g4 on purpose, see SharedGrammarCoreTest, which guards the copies. What differs: the model
// has no layout (at, width, compartments, routes, label positions), the IDs of packages, classes and relations are
// mandatory here, and every element which can lie in a package has an  in  reference.
// ============================================================

// ============================================================
// Parser rules
// ============================================================

clm
    : settingsSpec? profileSection modelSection diagramsSection appendixSection? EOF
    ;

// What the application remembers about the model and the state of its change tracking, like the settings of a Specman
// model. It stands in front of the first marker, each entry is optional and may stand once, and an absent entry is the
// default. The keys are checked by the parser of the model, not by the grammar, so that a new setting doesn't change it:
//   name="Bank"               the name of the model node, which the user can change
//   changeModeEnabled=true    changes are tracked right now
//   changeSetName=yellow      the change set whose marks are written
settingsSpec
    : SETTINGS LBRACE settingEntry* RBRACE
    ;

settingEntry
    : settingKey=NAME EQUALS (word | NUMBER | QUOTED_STRING)
    ;

// ------------------------------------------------------------ profile

profileSection
    : PROFILE_MARK profileElement*
    ;

// Packages only group the stereotypes, they are no part of the model tree and live in the profile section. A package lies in
// another one by `in`, a stereotype lies in a package by `in` right behind its ID, none means the top level.
profileElement
    : profilePackageDecl
    | stereotypeDecl
    ;

profilePackageDecl
    : PACKAGE name ELEMENT_ID parentRef=inRef?
    ;

// The properties of a meta tag configuration of Specman: name, label, icon and colors. The tagged value keys of the
// stereotype in braces. Change tracking doesn't apply here. The metaclass which the stereotype applies to may be left
// out, which means Element, the root.
stereotypeDecl
    : STEREOTYPEDEF name ELEMENT_ID parentRef=inRef? appliesToSpec? labelSpec? iconSpec? styleSpec? tagKeys?
    ;

// A metaclass of UML by its name: Element, Classifier, Class, Interface, Enumeration, Lifeline, CombinedFragment. The
// parser checks the name, the grammar can't.
appliesToSpec
    : FOR NAME
    ;

labelSpec
    : LABEL QUOTED_STRING
    ;

// The markup of an SVG between backticks. A backtick in it is written as the character reference &#96;, so the SVG
// stays valid, and the token ends at the next backtick.
iconSpec
    : ICON BACKTICK_TEXT
    ;

tagKeys
    : LBRACE tagKey (COMMA tagKey)* RBRACE
    ;

tagKey
    : word
    ;

// ------------------------------------------------------------ model

modelSection
    : MODEL_MARK modelElement*
    ;

modelElement
    : packageDecl
    | classDecl
    | relation
    | assocClassLink
    ;

packageDecl
    : PACKAGE name nameChange=textChange? packageId=ELEMENT_ID packageMark=changeMark? parentRef=inRef? COLLAPSED?
    ;

inRef
    : IN HEX_ID
    ;

classDecl
    : CLASS classHead classBody?
    | INTERFACE classHead classBody?
    | ENUM classHead classBody?
    ;

// Fixed order. The ID and the change mark after the name belong to the class, those after the stereotype to the
// stereotype: the ID of a stereotype is the one of its declaration in the profile, the text is only informative.
classHead
    : name nameChange=textChange? classId=ELEMENT_ID classMark=changeMark? parentRef=inRef? styleSpec?
      (STEREOTYPE stereotypeChange=textChange? stereotypeId=ELEMENT_ID? stereotypeMark=changeMark?)? taggedValues?
    ;

taggedValues
    : LBRACE taggedValue (COMMA taggedValue)* RBRACE
    ;

taggedValue
    : word keyChange=textChange? EQUALS (word | NUMBER | QUOTED_STRING)? valueChange=textChange? changeMark?
    ;

classBody
    : LBRACE member* RBRACE
    ;

member
    : attribute
    | method
    ;

attribute
    : ELLIPSIS
    | (visibility visibilityChange=textChange?)? wordOrString nameChange=textChange? ELEMENT_ID? changeMark?
      (COLON wordOrString typeChange=textChange?)? infos? HIDDEN_MARK?
    ;

method
    : (visibility visibilityChange=textChange?)? methodName parameters nameChange=textChange? ELEMENT_ID? changeMark?
      (COLON wordOrString typeChange=textChange?)? infos? HIDDEN_MARK?
    ;

methodName
    : plainWord
    | QUOTED_STRING
    ;

parameters
    : LPAREN (parameter (COMMA parameter)*)? RPAREN
    ;

parameter
    : parameterText (changeMark | textChange)?
    ;

parameterText
    : (word | NUMBER | DOTDOT | STAR | EQUALS | COLON | QUOTED_STRING)+
    ;

visibility
    : PLUS
    | MINUS
    | HASH
    | TILDE
    ;

infos
    : LBRACK info (COMMA info)* RBRACK
    ;

info
    : infoText (changeMark | textChange)?
    ;

infoText
    : (word | NUMBER | DOTDOT | STAR | EQUALS | QUOTED_STRING)+
    ;

wordOrString
    : word
    | QUOTED_STRING
    ;

name
    : NAME
    | HEX_ID
    | QUOTED_STRING
    ;

diagramName
    : NAME
    | HEX_ID
    | QUOTED_STRING
    ;

// The look of a class: the model carries it, and it counts in every diagram, where the class is shown. A diagram may
// give a placement a style of its own, which then differs from the model on purpose. Without one, the style of the
// model applies. The user is meant to set the style in the model, so that it looks the same in all diagrams.
// A relation has no style in the model.
styleSpec
    : STYLE LPAREN styleEntry (COMMA styleEntry)* RPAREN
    ;

styleEntry
    : colorKey=(FILL | TEXTCOLOR | LINECOLOR) EQUALS QUOTED_STRING
    | FONT EQUALS word
    | FONTSIZE EQUALS NUMBER
    ;

changeMark
    : CHANGE LPAREN changeType=word COMMA changeSet=wordOrString RPAREN
    ;

textChange
    : WAS LPAREN changeSet=wordOrString (COMMA backup=backupText)? RPAREN
    ;

backupText
    : wordOrString
    | bareMultiplicity
    ;

// ------------------------------------------------------------ relations

// Without the layout of the diagram: no style, no route, no positions of labels and multiplicities. The ID is mandatory.
relation
    : associationRelation
    | extendsRelation
    | implementsRelation
    | dependencyRelation
    ;

associationRelation
    : type=(ASSOCIATION | AGGREGATION | COMPOSITION) relationId=ELEMENT_ID changeMark?
      from=HEX_ID (fromMultiplicity=multiplicity fromMultiplicityChange=textChange?)?
      (ARROW | LINE | BACK_ARROW | BOTH_ARROW)
      (toMultiplicity=multiplicity toMultiplicityChange=textChange?)? to=HEX_ID
      (label=QUOTED_STRING labelChange=textChange?)?
    ;

extendsRelation
    : EXTENDS relationId=ELEMENT_ID changeMark? from=HEX_ID ARROW to=HEX_ID (label=QUOTED_STRING labelChange=textChange?)?
    ;

implementsRelation
    : IMPLEMENTS relationId=ELEMENT_ID changeMark? from=HEX_ID ARROW to=HEX_ID (label=QUOTED_STRING labelChange=textChange?)?
    ;

dependencyRelation
    : DEPENDENCY relationId=ELEMENT_ID changeMark? from=HEX_ID ARROW to=HEX_ID (label=QUOTED_STRING labelChange=textChange?)?
    ;

multiplicity
    : bareMultiplicity
    | QUOTED_STRING
    ;

bareMultiplicity
    : NUMBER (DOTDOT (NUMBER | STAR))?
    | STAR
    ;

// The association class of a relation: the class, then the relation, both named by their IDs.
assocClassLink
    : ASSOCCLASS linkId=ELEMENT_ID? changeMark? classRef=HEX_ID LINE relationRef=HEX_ID
    ;

// ------------------------------------------------------------ diagrams

diagramsSection
    : DIAGRAMS_MARK diagramEnvelope*
    ;

// The content is one token. kind is the first word of the diagram source (classdiagram, sequencediagram, ...). The
// change mark and the in reference belong to the diagram as an element of the model tree.
diagramEnvelope
    : DIAGRAM diagramId=ELEMENT_ID diagramMark=changeMark? kind=NAME diagramName? nameChange=textChange? parentRef=inRef? BACKTICK_TEXT
    ;

// ------------------------------------------------------------ appendix

appendixSection
    : APPENDIX_MARK
    ;

// A plain word, including the keywords: they are only reserved where a class name is expected.
word
    : plainWord
    | CHANGE
    | WAS
    ;

// A word which can't be taken for the start of a mark: the name of a method is followed by parentheses, which change(...)
// and was(...) also have, so a method with one of these names has it in double quotes.
plainWord
    : NAME
    | HEX_ID
    | PACKAGE | IN | COLLAPSED | DIAGRAM | STEREOTYPEDEF | FOR | LABEL | ICON | SETTINGS
    | CLASS | INTERFACE | ENUM | ASSOCCLASS | ASSOCIATION | AGGREGATION | COMPOSITION | EXTENDS | IMPLEMENTS | DEPENDENCY
    | STYLE | FILL | TEXTCOLOR | LINECOLOR | FONT | FONTSIZE
    ;

// ============================================================
// Lexer rules
// ============================================================

PROFILE_MARK  : '=== PROFILE ===' ;
MODEL_MARK    : '=== MODEL ===' ;
DIAGRAMS_MARK : '=== DIAGRAMS ===' ;
APPENDIX_MARK : '=== APPENDIX ===' ;

PACKAGE       : 'package' ;
IN            : 'in' ;
COLLAPSED     : 'collapsed' ;
SETTINGS      : 'settings' ;
DIAGRAM       : 'diagram' ;
STEREOTYPEDEF : 'stereotype' ;
FOR           : 'for' ;
LABEL         : 'label' ;
ICON          : 'icon' ;
CLASS         : 'class' ;
INTERFACE     : 'interface' ;
ENUM          : 'enum' ;
ASSOCCLASS    : 'assocclass' ;
ASSOCIATION   : 'association' ;
AGGREGATION   : 'aggregation' ;
COMPOSITION   : 'composition' ;
EXTENDS       : 'extends' ;
IMPLEMENTS    : 'implements' ;
DEPENDENCY    : 'dependency' ;
WAS          : 'was' ;
CHANGE       : 'change' ;
STYLE        : 'style' ;
FILL         : 'fill' ;
TEXTCOLOR    : 'textcolor' ;
LINECOLOR    : 'linecolor' ;
FONT         : 'font' ;
FONTSIZE     : 'fontsize' ;

ARROW        : '->' ;
BACK_ARROW   : '<-' ;
BOTH_ARROW   : '<->' ;
LINE         : '--' ;
ELLIPSIS     : '...' ;
DOTDOT       : '..' ;
STAR         : '*' ;
EQUALS       : '=' ;
COMMA        : ',' ;
COLON        : ':' ;
LPAREN       : '(' ;
RPAREN       : ')' ;
LBRACE       : '{' ;
RBRACE       : '}' ;
LBRACK       : '[' ;
RBRACK       : ']' ;
PLUS         : '+' ;
MINUS        : '-' ;
HASH         : '#' ;
TILDE        : '~' ;

// Element ID: 8 lower-case hex characters in parentheses, like Specman step IDs, e.g. (04de91aa).
ELEMENT_ID   : '(' HEX HEX HEX HEX HEX HEX HEX HEX ')' ;

// The mark of an attribute which the diagram doesn't show, at the end of its line.
HIDDEN_MARK  : '(hidden)' ;

// <<Entity>>
STEREOTYPE   : '<<' ~[>\r\n]+ '>>' ;

// Reference to the ID of an element, without parentheses. Defined before NUMBER and NAME so that it wins over
// them when a word of exactly 8 hex characters is read. Where a name or word is expected the parser accepts it
// as one (rules name, word, diagramName), so such a word still works as a class or attribute name.
HEX_ID       : HEX HEX HEX HEX HEX HEX HEX HEX ;

// Signed integer: coordinates, widths, offsets, and the numbers of multiplicities (1, 0..1, 1..*).
NUMBER       : '-'? [0-9]+ ;

NAME         : [\p{L}_] [\p{L}\p{N}_]* (('-' | '/') [\p{L}\p{N}_]+)* ;

// Names and types with spaces, relation labels, note texts. A quote or backslash inside is escaped by a backslash.
// A backtick can't be written as it is, see the escapes in ClassDiagram_V001.
QUOTED_STRING : '"' ( ~["\\`] | '\\' . )* '"' ;

// The source of a diagram, or the markup of an icon, between two backticks, for this grammar a single token.
BACKTICK_TEXT : '`' ~[`]* '`' ;

WS           : [ \t\r\n]+ -> skip ;
LINE_COMMENT : '//' ~[\r\n]* -> skip ;

fragment HEX : [0-9a-f] ;
