grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

CLASS : 'class' ;
INT : 'int' ;
PUBLIC : 'public' ;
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

INTEGER : [0-9] ;
ID : [a-zA-Z]+ ;

WS : [ \t\n\r\f]+ -> skip ;

program
    : (importDeclaration)* classDeclaration EOF
    ;

importDeclaration
    : (IMPORT
      name=ID ('.' values+=ID) * ';')
    ;

classDeclaration
    : CLASS name=ID ('extends' extendsName=ID)? '{' (varDeclaration) * (methodDeclaration) * '}'
    ;

varDeclaration
    : (PUBLIC)?(PRIVATE)? type value=ID ';'
    ;

methodDeclaration
    : (PUBLIC)? type methodName=ID '(' ( type ID ( ',' type ID )* )? ')' '{' (varDeclaration) * (statement) * 'return' expression ';' '}'
    | (PUBLIC)? STATIC VOID methodName=MAIN '(' STRING '[' ']' args=ID ')' '{' (varDeclaration)* (statement) * '}'
    ;

type locals [boolean isArray = false]
    : name=INT '[]' {$isArray=true;}
    | name=INT '...'
    | name=BOOL
    | name=INT
    | name=ID
    | name=STRING
    | name=VOID
    ;

statement
    : '{' ( statement )* '}'
    | IF '(' expression ')' statement ELSE statement
    | WHILE '(' expression ')' statement
    | expression ';'
    | var=ID '=' expression ';'
    | var=ID '[' expression ']' '=' expression ';'
    ;

expression
    : expression '[' expression ']'
    | expression '.' op='length'
    | expression '.' name=ID '(' ( expression (',' expression)*) ? ')'  // MethodCall
    | 'new' INT '[' expression ']'                                      // NewArray
    | 'new' name=ID '(' ')'                                             // NewObject
    | expression op=( '*' | '/' ) expression                            // BinaryOp
    | expression op=( '+' | '-' ) expression                            // BinaryOp
    | expression op='<' expression                                      // BinaryOp
    | expression op='&&' expression                                     // BinaryOp
    | op='!' expression                                                 // UnaryOp
    | '(' expression ')'
    | '[' ( expression ( ',' expression )* )? ']'
    | value=INT
    | value=TRUE
    | value=FALSE
    | value=ID
    | value=THIS
    ;