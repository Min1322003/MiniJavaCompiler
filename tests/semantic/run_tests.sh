#!/bin/bash

set -e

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

    echo "Testing: $file"

    output=$(java -cp "out:antlr-4.13.2-complete.jar" \
        SymbolTableDemo "$file")

    test_passed=true

    for expected in "$@"; do
        if ! echo "$output" | grep -Fq "$expected"; then
            echo "  FAIL: Expected message not found:"
            echo "  $expected"
            test_passed=false
        fi
    done

    if [ "$test_passed" = true ]; then
        echo "  PASS"
        passed=$((passed + 1))
    else
        echo "  FAIL"
        failed=$((failed + 1))
        echo
        echo "$output"
    fi

    echo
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

echo "========================================"
echo "TEST SUMMARY"
echo "========================================"
echo "Passed: $passed"
echo "Failed: $failed"
echo "Total:  $((passed + failed))"

if [ "$failed" -gt 0 ]; then
    exit 1
fi

echo
echo "All semantic tests passed!"
