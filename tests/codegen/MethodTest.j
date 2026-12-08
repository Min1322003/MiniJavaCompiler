.class public MethodTest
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
    .limit locals 3

    new Calculator
    dup
    invokespecial Calculator/<init>()V
    astore 1
    aload 1
    bipush 10
    bipush 20
    invokevirtual Calculator/add(II)I
    istore 2
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iload 2
    invokevirtual java/io/PrintStream/println(I)V
    return
.end method
