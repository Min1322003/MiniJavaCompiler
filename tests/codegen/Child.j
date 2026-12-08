.class public Child
.super Parent


.method public <init>()V
    .limit stack 1
    .limit locals 1

    aload_0
    invokespecial Parent/<init>()V
    return
.end method
.method public doubleValue()I
    .limit stack 100
    .limit locals 1

    aload_0
    getfield Child/value I
    iconst_2
    imul
    ireturn
.end method

