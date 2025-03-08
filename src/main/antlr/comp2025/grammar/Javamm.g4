grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

CLASS : 'class' ;
INT : 'int' ;
PUBLIC : 'public' ;
PRIVATE : 'private' ;
BOOL : 'boolean' ;
RETURN : 'return' ;
IMPORT : 'import';
STATIC : 'static';
VOID : 'void';
MAIN : 'main';
STRING : 'String';
IF : 'if';
ELSE : 'else';
WHILE : 'while';
LENGTH : 'length';
NEW : 'new';
TRUE : 'true';
FALSE : 'false';
THIS : 'this';

INTEGER : [0-9]+ ;
ID : [a-zA-Z]+ ;

WS : [ \t\n\r\f]+ -> skip ;

program
    : (importDeclaration)* classDeclaration EOF
    ;

importDeclaration
    : IMPORT name=ID ('.' values+=ID)* ';'
    ;

classDeclaration
    : CLASS name=ID ('extends' extendsName=ID)? '{' (varDeclaration)* (methodDeclaration)* '}'
    ;

varDeclaration
    : (PUBLIC)? (PRIVATE)? type value=ID ('=' expression)? ';'
    ;

methodDeclaration
    : (PUBLIC)? type methodName=ID '(' (type ID (',' type ID)*)? ')' '{' (varDeclaration)* (statement)* (RETURN expression ';')? '}'
    | (PUBLIC)? STATIC VOID methodName=MAIN '(' STRING '[' ']' args=ID ')' '{' (varDeclaration)* (statement)* '}'
    ;

type
    : name=BOOL
    | name=INT ('[' ']')?
    | name=INT
    | name=ID
    | name=STRING
    | name=VOID
    ;

statement
    : '{' (statement)* '}'
    | varDeclaration
    | var=ID '=' expression ';'
    | var=ID '[' expression ']' '=' expression ';'
    | IF '(' expression ')' statement (ELSE statement)?
    | WHILE '(' expression ')' statement
    | expression ';'
    ;

expression
    : expression '[' expression ']'  // array indexing
    | expression '.' op='length'     // .length access
    | expression '.' name=ID '(' (expression (',' expression)*)? ')'  // method call
    | NEW INT '[' expression ']'    // new array
    | NEW name=ID '(' ')'           // new object
    | expression op=('*' | '/' | '+' | '-' | '<' | '>' | '==' | '&&' | '%') expression  // binary ops
    | op='!' expression               // unary op
    | '(' expression ')'              // parens
    | value=INTEGER
    | value=TRUE
    | value=FALSE
    | value=ID
    | value=THIS
    ;
