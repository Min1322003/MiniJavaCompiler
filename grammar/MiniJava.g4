grammar MiniJava;

goal
    : mainClass classDeclaration* EOF
    ;

mainClass
    : 'class' identifier '{'
      'public' 'static' 'void' 'main'
      '(' 'String' '[' ']' identifier ')'
      '{'
      varDeclaration*
      statement*
      '}'
      '}'
    ;

classDeclaration
    : 'class' identifier ('extends' identifier)?
      '{'
      varDeclaration*
      methodDeclaration*
      '}'
    ;

varDeclaration
    : type identifier ('=' expression)? ';'
    ;

methodDeclaration
    : 'public' type identifier
      '(' (type identifier (',' type identifier)*)? ')'
      '{'
      varDeclaration*
      statement*
      'return' expression ';'
      '}'
    ;

type
    : 'int' '[' ']'
    | 'boolean'
    | 'int'
    | 'double'
    | 'String'
    | identifier
    ;

statement
    : '{' statement* '}'                                      # BlockStat
    | 'if' '(' expression ')' statement 'else' statement      # IfStat
    | 'while' '(' expression ')' statement                    # WhileStat
    | 'System' '.' 'out' '.' 'println'
      '(' expression ')' ';'                                  # PrintStat
    | identifier '=' expression ';'                            # AssignStat
    | identifier '[' expression ']' '=' expression ';'         # ArrayAssignStat
    ;

expression
    : expression '[' expression ']'                                      # ArrayLookupExpr
    | expression '.' 'length'                                            # ArrayLengthExpr
    | expression '.' identifier '(' (expression (',' expression)*)? ')'  # CallExpr
    | '!' expression                                                     # NotExpr
    | expression op=('*' | '/') expression                               # MultExpr
    | expression op=('+' | '-') expression                               # AddExpr
    | expression op=('<' | '>' | '<=' | '>=') expression                 # RelationalExpr
    | expression op=('==' | '!=') expression                             # EqualityExpr
    | expression '&&' expression                                         # AndExpr
    | INT                                                                # IntLitExpr
    | DOUBLE_LITERAL                                                     # DoubleLitExpr
    | STRING_LITERAL                                                     # StringLitExpr
    | 'true'                                                             # TrueLitExpr
    | 'false'                                                            # FalseLitExpr
    | identifier                                                         # IdExpr
    | 'this'                                                             # ThisExpr
    | 'new' 'int' '[' expression ']'                                     # NewArrayExpr
    | 'new' identifier '(' ')'                                           # NewObjectExpr
    | '(' expression ')'                                                 # ParenExpr
    ;

identifier
    : IDENTIFIER
    ;

// Lexer rules

DOUBLE_LITERAL
    : [0-9]+ '.' [0-9]+
    ;

INT
    : [0-9]+
    ;

STRING_LITERAL
    : '"' ('\\' . | ~["\\\r\n])* '"'
    ;

IDENTIFIER
    : [a-zA-Z_] [a-zA-Z_0-9]*
    ;

WS
    : [ \t\r\n]+ -> skip
    ;

COMMENT
    : '/*' .*? '*/' -> skip
    ;

LINE_COMMENT
    : '//' ~[\r\n]* -> skip
    ;
