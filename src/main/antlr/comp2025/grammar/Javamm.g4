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
    : 'import'
      ID ('.' ID) * ';'
    ;

classDeclaration
    : 'class' ID ('extends' ID) ? '{' (varDeclaration) * (methodDeclaration) * '}'
    ;

varDeclaration
    : type ID ';'
    ;

methodDeclaration
    : ('public')? type ID '(' ( type ID ( ',' type ID )* )? ')' '{' (varDeclaration) * (statement) * 'return' expression ';' '}'
    | ('public')? 'static' 'void' 'main' '(' 'String' '[' ']' ID ')' '{' (varDeclaration)* (statement) * '}'
    ;

type locals [boolean isArray = false]
    : INT '[]'
    | INT '...'
    | BOOL
    | INT
    | ID
    ;

statement
    : '{' ( statement )* '}'
    | IF '(' expression ')' statement ELSE statement
    | WHILE '(' expression ')' statement
    | expression ';'
    | ID '=' expression ';'
    | ID '[' expression ']' '=' expression ';'
    ;

expression
    : expression ('&&' | '<' | '+' | '-' | '*' | '/' ) expression
    | expression '[' expression ']'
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

/*
program
    : classDecl EOF
    ;


classDecl
    : CLASS name=ID
        '{'
        methodDecl*
        '}'
    ;

varDecl
    : type name=ID ';'
    ;

type
    : name= INT ;

methodDecl locals[boolean isPublic=false]
    : (PUBLIC {$isPublic=true;})?
        type name=ID
        '(' param ')'
        '{' varDecl* stmt* '}'
    ;

param
    : type name=ID
    ;

stmt
    : expr '=' expr ';' #AssignStmt //
    | RETURN expr ';' #ReturnStmt
    ;

expr
    : expr op= '*' expr #BinaryExpr //
    | expr op= '+' expr #BinaryExpr //
    | value=INTEGER #IntegerLiteral //
    | name=ID #VarRefExpr //
    ;

*/
