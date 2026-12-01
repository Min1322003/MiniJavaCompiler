#!/bin/bash

set -e

echo "=============================================="
echo "       MINIJAVA SEMANTIC ANALYSIS TESTS"
echo "=============================================="
echo

echo "Compiling MiniJava compiler..."

javac -cp "antlr-4.13.2-complete.jar" \
    -d out generated/*.java src/semantic/*.java

echo "Compilation successful."
echo

passed=0
failed=0

run_test() {
    file="$1"
    shift

    echo
    echo "################################################"
    echo "TEST: $file"
    echo "################################################"
    echo

    output=$(java -cp "out:antlr-4.13.2-complete.jar" \
        SymbolTableDemo "$file" 2>&1)

    # Display the complete compiler output.
    echo "$output"

    # Check that every expected diagnostic appears.
    test_passed=true

    for expected in "$@"; do
        if ! echo "$output" | grep -Fq "$expected"; then
            echo
            echo "MISSING EXPECTED MESSAGE: $expected"
            test_passed=false
        fi
    done

    echo
    echo "----------------------------------------------"

    if [ "$test_passed" = true ]; then
        echo "RESULT: PASS"
        passed=$((passed + 1))
    else
        echo "RESULT: FAIL"
        failed=$((failed + 1))
    fi

    echo "----------------------------------------------"
}

run_test tests/semantic/expression_errors.java \
    "requires numeric operands" \
    "condition of an if statement must be boolean" \
    "Array lookup requires an int[] expression"

run_test tests/semantic/invocation_errors.java \
    "expects int but received boolean" \
    "has no method named subtract"

run_test tests/semantic/duplicate_declarations.java \
    "Duplicate field declaration" \
    "Duplicate local variable declaration" \
    "Duplicate method declaration"

run_test tests/semantic/overload_errors.java \
    "Method overloading is not allowed"

run_test tests/semantic/override_errors.java \
    "Invalid override in class Child"

run_test tests/semantic/illegal_inheritance.java \
    "extends unknown class UnknownParent" \
    "cycle detected involving class A"

run_test tests/semantic/valid_program.java \
    "No declaration errors found." \
    "No inheritance or override errors found." \
    "No symbol resolution or type errors found."

run_test tests/semantic/valid_inheritance.java \
    "No declaration errors found." \
    "No inheritance or override errors found." \
    "No symbol resolution or type errors found."

run_test tests/semantic/type_conversion_errors.java \
    "Cannot assign double to variable whole of type int"

echo
echo
echo "=============================================="
echo "             FINAL TEST SUMMARY"
echo "=============================================="
echo
echo "Total tests : $((passed + failed))"
echo "Passed      : $passed"
echo "Failed      : $failed"
echo

if [ "$failed" -gt 0 ]; then
    echo "Some semantic tests failed."
    exit 1
fi

echo "All semantic tests passed!"
echo "=============================================="
