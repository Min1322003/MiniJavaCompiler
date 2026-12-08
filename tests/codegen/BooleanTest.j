.class public BooleanTest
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

    iconst_1
    istore 1
    iconst_0
    istore 2
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iload 1
    invokevirtual java/io/PrintStream/println(Z)V
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iload 2
    invokevirtual java/io/PrintStream/println(Z)V
    iload 1
    ifne IF_TRUE_0
    goto IF_FALSE_0
IF_TRUE_0:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 10
    invokevirtual java/io/PrintStream/println(I)V
    goto IF_END_0
IF_FALSE_0:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 20
    invokevirtual java/io/PrintStream/println(I)V
IF_END_0:
    iload 2
    ifne IF_TRUE_1
    goto IF_FALSE_1
IF_TRUE_1:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 30
    invokevirtual java/io/PrintStream/println(I)V
    goto IF_END_1
IF_FALSE_1:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 40
    invokevirtual java/io/PrintStream/println(I)V
IF_END_1:
    iconst_0
    istore 1
    iload 1
    ifne IF_FALSE_2
    goto AND_RIGHT_3
AND_RIGHT_3:
    goto IF_TRUE_2
IF_TRUE_2:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 50
    invokevirtual java/io/PrintStream/println(I)V
    goto IF_END_2
IF_FALSE_2:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 60
    invokevirtual java/io/PrintStream/println(I)V
IF_END_2:
WHILE_START_4:
    iload 1
    ifne WHILE_BODY_4
    goto WHILE_END_4
WHILE_BODY_4:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    bipush 70
    invokevirtual java/io/PrintStream/println(I)V
    goto WHILE_START_4
WHILE_END_4:
    return
.end method
