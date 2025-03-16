grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

CLASS : 'class' ;
INT : 'int' ;
PUBLIC : 'public' ;
PRIVATE : 'private' ;
BOOL : 'boolean' ;
DOUBLE : 'double';
FLOAT : 'float';
RETURN : 'return' ;
IMPORT : 'import';
STATIC : 'static';
VOID : 'void';
MAIN : 'main';
STRING : 'String';
IF : 'if';
ELSE : 'else';
ELSEIF : 'else if';
WHILE : 'while';
FOR : 'for';
LENGTH : 'length';
NEW : 'new';
TRUE : 'true';
FALSE : 'false';
THIS : 'this';

INTEGER : [0] | ([1-9][0-9]*) ;
ID : [a-zA-Z_$][a-zA-Z_$0-9]* ;

WS : [ \t\n\r\f]+ -> skip ;
SINGLE_COMMENT : '//' .*? '\n' -> skip ;
MULTI_COMMENT : '/*' .*? '*/' -> skip ;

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
    : name=BOOL #Boolean
    | name=INT ('...')? #IntType
    | name=DOUBLE #Double
    | name=FLOAT #Float
    | name=ID #ClassType
    | name=STRING #String
    | name=VOID #Void
    | name=INT '[' ']' #IntArray
    ;

stmt
    : '{' (stmt)* '}' #Brackets
    | varDecl #VarDeclStmt
    | var=ID '=' expr ';' #Assigment
    | var=ID '[' expr ']' '=' expr ';' #ArrayAssign
    | IF '(' expr ')' stmt (ELSEIF '(' expr ')' stmt)* (ELSE stmt)? #IfStmt
    | WHILE '(' expr ')' stmt #WhileStmt
    | FOR '(' stmt ';' expr ';' expr ')' stmt #ForStmt
    | expr ';' #ExprStmt
    ;

expr
    : expr '[' expr ']' #ArraySubscript                                               // array indexing
    | expr '.' op='length' #Length                                           // .length access
    | expr '.' name=ID '(' (expr (',' expr)*)? ')' #MethodCall               // method call
    | NEW name=INT '[' expr ']' #ArrayDeclaration                                // new array
    | NEW name=ID '(' ')' #NewObject                                         // new object
    | expr op=('*' | '/' | '+' | '-' | '<' | '>' | '<=' | '>=' | '==' | '!=' | '+=' | '-=' | '*=' | '/=' | '&&' | '||' | '%') expr #BinaryOp  // binary ops
    | op='!' expr #Negation                                                  // unary op
    | '(' expr ')' #Parentesis                                               // parens
    | '[' expr (',' expr)* ']' #ArrayLiteral                                 // array literal
    | value=INTEGER #Integer
    | value=TRUE #Identifier
    | value=FALSE #Identifier
    | value=ID #Identifier
    | value=THIS #Object
    ;


