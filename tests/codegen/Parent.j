.class public Parent
.super java/lang/Object

.field public value I

.method public <init>()V
    .limit stack 1
    .limit locals 1

    aload_0
    invokespecial java/lang/Object/<init>()V
    return
.end method
.method public setValue(I)I
    .limit stack 100
    .limit locals 2

    aload_0
    iload 1
    putfield Parent/value I
    aload_0
    getfield Parent/value I
    ireturn
.end method

