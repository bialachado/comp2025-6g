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
ID : [a-zA-Z][a-zA-Z0-9]* ;

WS : [ \t\n\r\f]+ -> skip ;

program
    : (importDecl)* classDecl EOF
    ;

importDecl
    : IMPORT name=ID ('.' values+=ID)* ';'
    ;

classDecl
    : CLASS name=ID ('extends' extendsName=ID)? '{' (varDecl)* (methodDecl)* '}'
    ;

varDecl
    : type ID ('[' ']')* ('=' expr)? ';'
    ;

methodDecl
   : PUBLIC? STATIC VOID MAIN '(' 'String' '[' ']' ID? ')' '{' (varDecl)* (stmt)* '}'
   | (PUBLIC)? (STATIC)? type methodName=ID '(' (type ID (',' type ID)*
   | type '...' ID)? ')' '{' (varDecl)* (stmt)* (RETURN expr ';')? '}'
   ;

type
    : name=BOOL
    | name=INT ('[' ']')?
    | name=ID
    | name=STRING
    | name=VOID
    ;

stmt
    : '{' (stmt)* '}'
    | varDecl
    | var=ID '=' expr ';'
    | var=ID '[' expr ']' '=' expr ';'
    | IF '(' expr ')' stmt (ELSE stmt)?
    | WHILE '(' expr ')' stmt
    | expr ';'
    ;

expr
    : expr '[' expr ']'                                                    // array indexing
    | expr '.' op='length'                                                 // .length access
    | expr '.' name=ID '(' (expr (',' expr)*)? ')'                         // method call
    | NEW type '[' expr ']'                                                // new array
    | NEW name=ID '(' ')'                                                  // new object
    | expr op=('*' | '/' | '+' | '-' | '<' | '>' | '==' | '&&' | '%') expr // binary ops
    | op='!' expr                                                          // unary op
    | '(' expr ')'                                                         // parens
    | '[' expr (',' expr)* ']'                                             // array literal
    | value=INTEGER
    | value=TRUE
    | value=FALSE
    | value=ID
    | value=THIS
    ;


