.class public Hello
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
    .limit locals 1

    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 10
    bipush 20
    iconst_3
    imul
    iadd
    invokevirtual java/io/PrintStream/println(I)V
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 10
    bipush 20
    iadd
    iconst_3
    imul
    invokevirtual java/io/PrintStream/println(I)V
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 100
    iconst_5
    idiv
    iconst_4
    isub
    invokevirtual java/io/PrintStream/println(I)V
    return
.end method
