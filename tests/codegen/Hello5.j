.class public Hello5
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
    iconst_0
    if_icmpgt AND_RIGHT_1
    goto IF_FALSE_0
AND_RIGHT_1:
    iload 1
    bipush 20
    if_icmplt IF_TRUE_0
    goto IF_FALSE_0
IF_TRUE_0:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iconst_1
    invokevirtual java/io/PrintStream/println(I)V
    goto IF_END_0
IF_FALSE_0:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iconst_0
    invokevirtual java/io/PrintStream/println(I)V
IF_END_0:
    iload 1
    iconst_5
    if_icmpeq IF_FALSE_2
    goto IF_TRUE_2
IF_TRUE_2:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iconst_2
    invokevirtual java/io/PrintStream/println(I)V
    goto IF_END_2
IF_FALSE_2:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iconst_3
    invokevirtual java/io/PrintStream/println(I)V
IF_END_2:
    goto AND_RIGHT_4
AND_RIGHT_4:
    goto IF_TRUE_3
IF_TRUE_3:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iconst_4
    invokevirtual java/io/PrintStream/println(I)V
    goto IF_END_3
IF_FALSE_3:
    getstatic java/lang/System/out Ljava/io/PrintStream;
    iconst_5
    invokevirtual java/io/PrintStream/println(I)V
IF_END_3:
    return
.end method
