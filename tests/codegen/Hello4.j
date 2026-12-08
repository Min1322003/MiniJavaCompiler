.class public Hello4
.super java/lang/Object

.method public <init>()V
    .limit stack 1
    .limit locals 1

    aload_0
    invokespecial java/lang/Object/<init>()V
    return
.end method

.method public static main([Ljava/lang/String;)V
    .limit stack 100
    .limit locals 2

    iconst_3
    istore 1
    iconst_1
    istore 1
WHILE_START_0:
    iload 1
    iconst_3
    if_icmple WHILE_BODY_0
    goto WHILE_END_0
WHILE_BODY_0:
    iload 1
    iconst_2
    if_icmpeq IF_TRUE_1
    goto IF_FALSE_1
IF_TRUE_1:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 99
    invokevirtual java/io/PrintStream/println(I)V
    goto IF_END_1
IF_FALSE_1:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iload 1
    invokevirtual java/io/PrintStream/println(I)V
IF_END_1:
    iload 1
    iconst_1
    iadd
    istore 1
    goto WHILE_START_0
WHILE_END_0:
    return
.end method
