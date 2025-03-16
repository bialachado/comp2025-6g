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

// Definição de tokens para identificadores e literais
INTEGER : [0-9]+ ; // Números inteiros
ID : [a-zA-Z][a-zA-Z0-9]* ; // Identificadores

// Ignora espaços em branco e quebras de linha
WS : [ \t\n\r\f]+ -> skip ;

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
    : name=INT ArraySuffix {$isArray=true;}
    | name=INT VARARGS {$isVarArgs=true; $isArray=true;}
    | name=INT
    | name=BOOL
    | name=VOID
    | name=STRING
    | name=ID
    | name=MAIN
    | name=LENGTH
    ;

// Declaração de retorno
returnStmt
    : RETURN expr ';'
    ;

// Definição de instruções (statements)
stmt
    : '{' (stmt)* '}'                                           // Bloco de código
    | varDecl                                                   // Declaração de variável
    | var=ID '=' expr ';'                                       // Atribuição de variável
    | var=ID '[' expr ']' '=' expr ';'                          // Atribuição em arrays
    | IF '(' expr ')' stmt (ELSE stmt)?                         // Estrutura de controle if-else
    | WHILE '(' expr ')' stmt                                   // Estrutura de controle while
    | expr ';'                                                  // Expressões simples
    | RETURN expr ';'                                           // Instrução de retorno
    ;

// Definição de expressões
expr
    : expr '[' expr ']'                                                    // Indexação de array
    | expr '.' op='length'                                                 // Acesso ao atributo .length
    | expr '.' name=ID '(' (expr (',' expr)*)? ')'                         // Chamada de método
    | NEW type '[' expr ']'                                                // Criação de novo array
    | NEW name=ID '(' ')'                                                  // Instanciação de objeto
    | expr op=('*' | '/' | '+' | '-' | '<' | '>' | '==' | '&&' | '%') expr // Operações binárias
    | op='!' expr                                                          // Operação unária (negação)
    | '(' expr ')'                                                         // Parênteses para agrupamento
    | '[' expr (',' expr)* ']'                                             // Inicialização de array
    | value=INTEGER                                                        // Valores inteiros
    | value=TRUE                                                           // Valores booleanos
    | value=FALSE
    | value=ID                                                             // Identificadores
    | value=THIS                                                           // Referência a this
    ;