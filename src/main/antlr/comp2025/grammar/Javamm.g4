grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

// Definição de tokens para palavras-chave da linguagem
CLASS : 'class' ;
INT : 'int' ;
PUBLIC : 'public' ;
BOOL : 'boolean' ;
RETURN : 'return' ;
IMPORT : 'import';
STATIC : 'static';
VOID : 'void';
IF : 'if';
ELSE : 'else';
ELSEIF : 'else if';
WHILE : 'while';
FOR : 'for';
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
    : IMPORT name=ID ('.' values+=ID)* ';' // Importa pacotes
    ;


// Declaração de classes
classDecl
    : CLASS name=ID ('extends' extendsName=ID)? '{' (varDecl)* (methodDecl)* '}' // Pode herdar de outra classe
    ;

// Lista de parâmetros de métodos
params
    : param (',' param)*
    ;

// Definição de um parâmetro
param
    : type paramName=ID                     // Parâmetro variádico
    ;

// Declaração de variáveis
varDecl
    : type name=ID ';'          // Nome pode ser um identificador ou palavras-chave específicas
    ;

// Declaração de métodos, incluindo construtores e métodos principais
methodDecl locals[boolean isPublic=false, boolean isMain=false]
    : (PUBLIC {$isPublic=true;})? STATIC? type name=ID
        '(' params? ')'
        '{' (varDecl)* (stmt)* returnStmt '}' #MethodHasReturn
    | (PUBLIC {$isPublic=true;})? STATIC VOID name='main' {$isMain=true;}
        '(' ID ArraySuffix ID ')'
        '{' (varDecl)* (stmt)* '}'                                          #MethodDoesNotHaveReturn
    ;


// Definição de tipos suportados
// O uso de "locals" permite armazenar se um tipo é array ou varargs
// Tipos incluem primitivos, classes e palavras reservadas

type locals[boolean isArray=false, boolean isVarArgs=false]
    : name=INT ArraySuffix {$isArray=true;}                         #IntArray
    | name=INT VARARGS {$isVarArgs=true; $isArray=true;}            #IntVarargs
    | name=INT                                                      #Int
    | name=BOOL                                                     #Boolean
    | name=ID                                                       #ClassType
    ;

// Declaração de retorno
returnStmt
    : RETURN expr ';'
    ;

id
    : name=ID #Identifier
    ;

// Definição de instruções (statements)
stmt

    : '{' (stmt)* '}'                                                           #Brackets                               // Bloco de código
    | varDecl                                                                   #VarDeclStmt                            // Declaração de variável
    | id '=' expr ';'                                                           #Assigmnent                             // Atribuição de variável
    | id '[' expr ']' '=' expr ';'                                              #ArrayAssign                            // Atribuição em arrays
    | IF '(' expr ')' stmt (ELSEIF '(' expr ')' stmt)* (ELSE stmt)?             #IfStmt                                 // Estrutura de controle if-else
    | WHILE '(' expr ')' stmt                                                   #WhileStmt                              // Estrutura de controle while
    | FOR '(' stmt ';' expr ';' expr ')' stmt                                   #ForStmt                                // Estrutura de controle for
    | expr ';'                                                                  #ExprStmt                               // Expressões simples
    ;

// Definição de expressões
expr
    : expr '[' expr ']'                                                          #ArraySubscript                        // Indexação de array
    | expr '.' name=ID                                                           #FuncExpr                              // Acesso ao atributo .length
    | expr '.' name=ID '(' (expr (',' expr)*)? ')'                               #FuncExpr                              // Chamada de método
    | caller=ID '.' name=ID '(' (expr (',' expr)*)? ')'                                 #StaticMethodCall
    | NEW INT '[' expr ']'                                                       #ArrayDeclaration                      // Criação de novo array
    | NEW name=ID '(' ')'                                                        #NewObject                             // Instanciação de objeto
    | '(' expr ')'                                                               #Parentheses                           // Parênteses para agrupamento
    | op='!' expr                                                                #Negation                              // Operação unária (negação)
    | expr op=('*' | '/' | '%') expr                                             #BinaryExpr                            // Operações binárias
    | expr op=('+' | '-') expr                                                   #BinaryExpr
    | expr op=('<' | '>' | '<=' | '>=' | '==' | '!=') expr                       #BinaryExpr
    | expr op=('&&' | '||') expr                                                 #BinaryExpr
    | '[' expr (',' expr)* ']'                                                   #ArrayLiteral                          // Inicialização de array
    | value=INTEGER                                                              #IntegerLiteral                        // Valores inteiros
    | value=TRUE                                                                 #BooleanLiteral                        // Valores booleanos
    | value=FALSE                                                                #BooleanLiteral
    | name=ID                                                                    #VarRefExpr                            // Identificadores
    | name=THIS                                                                  #Object                                // Referência a this

    ;
