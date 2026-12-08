.class public Calculator
.super java/lang/Object

.field public value I

.method public <init>()V
    .limit stack 1
    .limit locals 1

    aload_0
    invokespecial java/lang/Object/<init>()V
    return
.end method
.method public add(I)I
    .limit stack 100
    .limit locals 2

    aload_0
    aload_0
    getfield Calculator/value I
    iload 1
    iadd
    putfield Calculator/value I
    aload_0
    getfield Calculator/value I
    ireturn
.end method

