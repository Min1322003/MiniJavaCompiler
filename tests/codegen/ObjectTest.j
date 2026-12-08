.class public ObjectTest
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

    new Box
    dup
    invokespecial Box/<init>()V
    astore 1
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 100
    invokevirtual java/io/PrintStream/println(I)V
    return
.end method
