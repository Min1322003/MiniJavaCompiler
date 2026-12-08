.class public ArrayTest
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

    iconst_5
    newarray int
    astore 1
    aload 1
    iconst_0
    bipush 10
    iastore
    aload 1
    iconst_1
    bipush 20
    iastore
    aload 1
    iconst_2
    bipush 30
    iastore
    getstatic java/lang/System/out Ljava/io/PrintStream;
    aload 1
    iconst_0
    iaload
    invokevirtual java/io/PrintStream/println(I)V
    getstatic java/lang/System/out Ljava/io/PrintStream;
    aload 1
    iconst_1
    iaload
    invokevirtual java/io/PrintStream/println(I)V
    getstatic java/lang/System/out Ljava/io/PrintStream;
    aload 1
    arraylength
    invokevirtual java/io/PrintStream/println(I)V
    iconst_0
    istore 2
WHILE_START_0:
    iload 2
    aload 1
    arraylength
    if_icmplt WHILE_BODY_0
    goto WHILE_END_0
WHILE_BODY_0:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    aload 1
    iload 2
    iaload
    invokevirtual java/io/PrintStream/println(I)V
    iload 2
    iconst_1
    iadd
    istore 2
    goto WHILE_START_0
WHILE_END_0:
    return
.end method
