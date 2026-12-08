.class public Hello3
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

    bipush 10
    istore 1
    iload 1
    bipush 20
    if_icmplt IF_TRUE_0
    goto IF_FALSE_0
IF_TRUE_0:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iload 1
    invokevirtual java/io/PrintStream/println(I)V
    goto IF_END_0
IF_FALSE_0:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 20
    invokevirtual java/io/PrintStream/println(I)V
IF_END_0:
    return
.end method
