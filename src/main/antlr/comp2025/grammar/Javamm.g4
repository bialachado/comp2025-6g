grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

// Definição de tokens para palavras-chave da linguagem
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

// Definição de tokens para identificadores e literais
INTEGER : [0] | ([1-9][0-9]*) ;  // Números inteiros
ID : [a-zA-Z_$][a-zA-Z_$0-9]* ;  // Identificadores

// Ignora espaços em branco e quebras de linha
WS : [ \t\n\r\f]+ -> skip ;
SINGLE_COMMENT : '//' .*? '\n' -> skip ;
MULTI_COMMENT : '/*' .*? '*/' -> skip ;

// Suporte para argumentos variáveis e arrays
VARARGS : '...';
ArraySuffix : '[' ']';

// Definição da regra principal da gramática
program
    : (importDecl)* classDecl EOF               // Um programa pode ter múltiplas importações e uma declaração de classe
    ;

// Definição de importações
importDecl
    : IMPORT name=(ID|MAIN) ('.' values+=(ID|MAIN))* ';' // Importa pacotes
    ;

// Declaração de classes
classDecl
    : CLASS name=(ID|MAIN) ('extends' extendsName=ID)? '{' (varDecl)* (methodDecl)* '}' // Pode herdar de outra classe
    ;

// Lista de parâmetros de métodos
params
    : param (',' param)*
    ;

// Definição de um parâmetro
param
    : type paramName=ID
    | type ArraySuffix paramName=ID                     // Parâmetro de array
    | type VARARGS paramName=ID                         // Parâmetro variádico
    ;

// Declaração de variáveis
varDecl
    : type name=(ID|STRING|MAIN|LENGTH) ';'          // Nome pode ser um identificador ou palavras-chave específicas
    ;

// Declaração de métodos, incluindo construtores e métodos principais
methodDecl locals[boolean isPublic=false, boolean isMain=false]
    : (PUBLIC {$isPublic=true;})? STATIC? type name=(ID|'length'|MAIN)
        '(' params? ')'
        '{' (varDecl)* (stmt)* returnStmt* '}'
    ;


// Definição de tipos suportados
// O uso de "locals" permite armazenar se um tipo é array ou varargs
// Tipos incluem primitivos, classes e palavras reservadas

type locals[boolean isArray=false, boolean isVarArgs=false]
    : name=INT ArraySuffix {$isArray=true;} #IntArray
    | name=INT VARARGS {$isVarArgs=true; $isArray=true;} #IntVarargs
    | name=INT #Int
    | name=BOOL #Boolean
    | name=VOID #Void
    | name=STRING #String
    | name=ID #ClassType
    | name=MAIN #Main
    | name=LENGTH #Len
    ;

// Declaração de retorno
returnStmt
    : RETURN expr ';'
    ;

// Definição de instruções (statements)
stmt
    : '{' (stmt)* '}' #Brackets                                                 // Bloco de código
    | varDecl #VarDeclStmt                                                      // Declaração de variável
    | var=ID '=' expr ';' #Assigment                                            // Atribuição de variável
    | var=ID '[' expr ']' '=' expr ';' #ArrayAssign                             // Atribuição em arrays
    | IF '(' expr ')' stmt (ELSEIF '(' expr ')' stmt)* (ELSE stmt)? #IfStmt     // Estrutura de controle if-else
    | WHILE '(' expr ')' stmt #WhileStmt                                        // Estrutura de controle while
    | FOR '(' stmt ';' expr ';' expr ')' stmt #ForStmt                          // Estrutura de controle for
    | expr ';' #ExprStmt                                                        // Expressões simples
    | RETURN expr ';' #ReturnExpr                                           // Instrução de retorno
    ;

// Definição de expressões
expr
    : expr '[' expr ']' #ArraySubscript                                                  // Indexação de array
    | expr '.' op='length' #Length                                                       // Acesso ao atributo .length
    | expr '.' name=ID '(' (expr (',' expr)*)? ')' #MethodCall                           // Chamada de método
    | NEW type '[' expr ']' #ArrayDeclaration                                            // Criação de novo array
    | NEW name=ID '(' ')' #NewObject                                                     // Instanciação de objeto
    | expr op=('*' | '/' | '+' | '-' | '<' | '>' | '<=' | '>=' | '==' | '!=' | '+=' | '-=' | '*=' | '/=' | '&&' | '||' | '%') expr #BinaryOp // Operações binárias
    | op='!' expr #Negation                                                          // Operação unária (negação)
    | '(' expr ')' #Parentesis                                                           // Parênteses para agrupamento
    | '[' expr (',' expr)* ']' #ArrayLiteral                                             // Inicialização de array
    | value=INTEGER #Integer                                                             // Valores inteiros
    | value=TRUE #Identifier                                                             // Valores booleanos
    | value=FALSE #Identifier
    | value=ID #Identifier                                                                // Identificadores
    | value=THIS #Object                                                                  // Referência a this
    ;
