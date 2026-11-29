<link rel="stylesheet" href="styles.css">

# Codegen Programmer Guide

An introduction to writing programs in the Codegen language.

---

## Table of Contents

1. [Introduction](#1-introduction)
2. [Your First Program: HelloWorld](#2-your-first-program-helloworld)
3. [Program Structure and Style](#3-program-structure-and-style)
4. [Data Types and Variables](#4-data-types-and-variables)
5. [Expressions and Operators](#5-expressions-and-operators)
6. [Output and Formatting](#6-output-and-formatting)
7. [Making Decisions](#7-making-decisions)
8. [Repeating Things](#8-repeating-things)
9. [Functions](#9-functions)
10. [Collections](#10-collections)
11. [Strings and Characters](#11-strings-and-characters)
12. [Classes and Objects](#12-classes-and-objects)
13. [Enumerations](#13-enumerations)
14. [Errors, Assertions and Contracts](#14-errors-assertions-and-contracts)
15. [Input, Command-Line Arguments and Files](#15-input-command-line-arguments-and-files)
16. [Handling Language Differences](#16-handling-language-differences)
17. [Worked Example: A Statistics Report](#17-worked-example-a-statistics-report)
18. [Where to Go Next](#18-where-to-go-next)

---

## 1. Introduction

Codegen is a programming language that exists to be translated into other
programming languages. You write a program once in a `.src` file. The Codegen
generator reads it and writes equivalent source code for any of seven targets:

| Code | Target |
|------|--------|
| `cpp` | C++ |
| `java` | Java |
| `js` | JavaScript (Node.js) |
| `pl` | Perl |
| `py` | Python |
| `rs` | Rust |
| `swift` | Swift |

```mermaid
flowchart LR
    src["HelloWorld.src"] --> gen["Codegen"]
    gen --> cpp["HelloWorld.cpp"] --> cppc["compile"] --> cppr["run"]
    gen --> java["HelloWorld.java"] --> javac["compile"] --> javar["run"]
    gen --> js["HelloWorld.js"] --> jsr["run"]
    gen --> pl["HelloWorld.pl"] --> plr["run"]
    gen --> py["HelloWorld.py"] --> pyr["run"]
    gen --> rs["HelloWorld.rs"] --> rsc["compile"] --> rsr["run"]
    gen --> swift["HelloWorld.swift"] --> swiftc["compile"] --> swiftr["run"]
```

This is useful when you want the same algorithm in several languages, when you
teach programming concepts without tying them to one language, or when you
want to compare how the same program looks in each target.

### What Codegen programs look like

Every statement starts with a keyword followed by a colon. Blocks open with a
`Begin...` keyword and close with a matching `End...` keyword. Types are
written in brackets that show what kind of type they are.

```codegen
BeginIf: count > 10
    PrintLine: "Big"
Else:
    PrintLine: "Small"
EndIf
```

| Notation | Meaning |
|----------|---------|
| `<int>` | A scalar type |
| `[<int>]` | A list of ints |
| `{<string>\|<int>}` | A map from string to int |
| `«<string>\|<int>»` | A tuple |
| `≤Color≥` | A user-defined type (class or enum) |

Indentation is not significant. The examples in this guide indent with tabs
and show them as four spaces.

### What to expect from the generated code

Codegen translates your program. It does not hide the differences between the
targets. A Codegen program is portable when it uses the common subset of the
seven languages, and this guide points out where you need to be careful. Look
for the **Portability** notes.

Most generated programs rely on small support libraries (`Utils`) that ship
with Codegen. You switch them on with `Pragma: UseUtils` (see
[chapter 3](#3-program-structure-and-style)). Most examples in this guide use it.

### How to use this guide

Each chapter introduces a few ideas and shows a complete program. The
programs are in `src/test/resources/` and are named `HelloWorld.src`,
`Guide*.src` and `StatsReport.src`. Each one was
generated for all seven targets and run. The output shown after a program is
the real output. Where a language behaves differently, the text says so. A
block marked *syntax only* comes from the language reference and was not run.

This guide teaches the language step by step. The two reference documents
cover everything in full:

- [Codegen Language Reference](codegen.html) lists every statement and operator.
- [Codegen Functions Reference](function_ref.html) lists every built-in function.

---

## 2. Your First Program: HelloWorld

Create the file `src/test/resources/HelloWorld.src`:

```codegen
Pragma: UseUnicode

BeginProgram: HelloWorld

BeginMain:
    PrintLine: "English:    Hello, World!"
    PrintLine: "Spanish:    ¡Hola, Mundo!"
    PrintLine: "French:     Bonjour, Monde!"
    PrintLine: "German:     Hallo, Welt!"
    PrintLine: "Japanese:   こんにちは、世界!"
    PrintLine: "Chinese:    你好，世界!"
    PrintLine: "Russian:    Привет, Мир!"
EndMain
EndProgram
```

A Codegen program has three parts:

- `BeginProgram: HelloWorld` names the program. The name must match the file
  name, because it becomes the class or module name in some targets.
- `BeginMain:` and `EndMain` hold the statements that run when the program starts.
- `EndProgram` closes the program.

`PrintLine:` writes its arguments followed by a newline. This program prints
"Hello, World!" in seven human languages.

`Pragma: UseUnicode` at the top switches on Unicode output. Without it, the C++
and Perl versions can't print non-ASCII text such as `¡`, `こんにちは` or `Привет`
correctly. Perl, for example, prints `Wide character in print` warnings and
garbles the Spanish line. Chapter 3 explains pragmas.

### Generating source code

The `codegen.sh` script takes the program name (without `.src`) and a target
language code. Run it from the project root:

```bash
./codegen.sh HelloWorld cpp
./codegen.sh HelloWorld java
./codegen.sh HelloWorld js
./codegen.sh HelloWorld pl
./codegen.sh HelloWorld py
./codegen.sh HelloWorld rs
./codegen.sh HelloWorld swift
```

The script reads `src/test/resources/HelloWorld.src` and writes
`test/HelloWorld.<target>`. Here is what it produces for each target.

**Python** (`test/HelloWorld.py`)

```python
#!/usr/bin/env python3;
# Begin Main
print("English:    Hello, World!")
print("Spanish:    ¡Hola, Mundo!")
print("French:     Bonjour, Monde!")
print("German:     Hallo, Welt!")
print("Japanese:   こんにちは、世界!")
print("Chinese:    你好，世界!")
print("Russian:    Привет, Мир!")
```

**Java** (`test/HelloWorld.java`)

```java
public class HelloWorld {

    public static void main(String[] args) {
        System.out.println("English:    Hello, World!");
        System.out.println("Spanish:    ¡Hola, Mundo!");
        System.out.println("French:     Bonjour, Monde!");
        System.out.println("German:     Hallo, Welt!");
        System.out.println("Japanese:   こんにちは、世界!");
        System.out.println("Chinese:    你好，世界!");
        System.out.println("Russian:    Привет, Мир!");
    }
}
```

**C++** (`test/HelloWorld.cpp`)

```cpp
#undef NDEBUG

#include <clocale>
#include <codecvt>
#include <iostream>
#include <string>

std::locale utf8loc(std::locale(), new std::codecvt_utf8<wchar_t>);
using namespace std;

int main(int argc, char **argv) {
    setlocale(LC_ALL, "en_US.UTF-8");
    wcout.imbue(utf8loc);
    wcin.imbue(utf8loc);

    wcout << L"English:    Hello, World!" << endl;
    wcout << L"Spanish:    ¡Hola, Mundo!" << endl;
    wcout << L"French:     Bonjour, Monde!" << endl;
    wcout << L"German:     Hallo, Welt!" << endl;
    wcout << L"Japanese:   こんにちは、世界!" << endl;
    wcout << L"Chinese:    你好，世界!" << endl;
    wcout << L"Russian:    Привет, Мир!" << endl;
    return 0;
}
```

**JavaScript** (`test/HelloWorld.js`)

```javascript
#!/usr/bin/env node;
const main = async () => {
    process.stdout.write("English:    Hello, World!" + '\n');
    process.stdout.write("Spanish:    ¡Hola, Mundo!" + '\n');
    process.stdout.write("French:     Bonjour, Monde!" + '\n');
    process.stdout.write("German:     Hallo, Welt!" + '\n');
    process.stdout.write("Japanese:   こんにちは、世界!" + '\n');
    process.stdout.write("Chinese:    你好，世界!" + '\n');
    process.stdout.write("Russian:    Привет, Мир!" + '\n');
    process.exit(0);
}
main().catch( e => { console.error(e) } );
```

**Perl** (`test/HelloWorld.pl`)

```perl
#!/usr/bin/env perl
use utf8;
use strict;
use warnings;

MAIN:
{
    binmode(STDOUT, ":utf8");
    binmode(STDERR, ":utf8");
    binmode(STDIN, ":utf8");
    print "English:    Hello, World!\n";
    print "Spanish:    ¡Hola, Mundo!\n";
    print "French:     Bonjour, Monde!\n";
    print "German:     Hallo, Welt!\n";
    print "Japanese:   こんにちは、世界!\n";
    print "Chinese:    你好，世界!\n";
    print "Russian:    Привет, Мир!\n";
}
```

**Rust** (`test/HelloWorld.rs`)

```rust
#![allow(dead_code)]
#![allow(non_snake_case)]
#![allow(non_upper_case_globals)]

fn main() {
    println!("English:    Hello, World!");
    println!("Spanish:    ¡Hola, Mundo!");
    println!("French:     Bonjour, Monde!");
    println!("German:     Hallo, Welt!");
    println!("Japanese:   こんにちは、世界!");
    println!("Chinese:    你好，世界!");
    println!("Russian:    Привет, Мир!");
}
```

**Swift** (`test/HelloWorld.swift`)

```swift
import Foundation

@main struct App {
    static func main() {
        print("English:    Hello, World!")
        print("Spanish:    ¡Hola, Mundo!")
        print("French:     Bonjour, Monde!")
        print("German:     Hallo, Welt!")
        print("Japanese:   こんにちは、世界!")
        print("Chinese:    你好，世界!")
        print("Russian:    Привет, Мир!")
        exit(EXIT_SUCCESS)
    }
}
```

The same seven `PrintLine:` statements became idiomatic code in each language:
a `main` function, the right output call, and the right program exit. In C++
and Perl, `UseUnicode` also adds the setup that makes the output UTF-8:
`wcout` with a UTF-8 locale in C++, and `binmode(STDOUT, ":utf8")` in Perl.

### Compiling and running

`compile_and_run.sh` takes the same two arguments, compiles the generated file
if the target needs it, and runs it. It also saves the output in
`test/output/HelloWorld.<target>.out`.

```bash
./compile_and_run.sh HelloWorld py
```

```text
English:    Hello, World!
Spanish:    ¡Hola, Mundo!
French:     Bonjour, Monde!
German:     Hallo, Welt!
Japanese:   こんにちは、世界!
Chinese:    你好，世界!
Russian:    Привет, Мир!
```

Command-line arguments for the program go after the target language code:
`./compile_and_run.sh GuideArgs py Ann Bob`.

### Folder layout

| Path | Contents |
|------|----------|
| `src/test/resources/` | Your `.src` programs (input) |
| `test/` | Generated source, compiled programs, and the `Utils` support files |
| `test/output/` | Captured output from `compile_and_run.sh` |
| `lib/` | The Codegen generator and its libraries (jar files) |
| `utils/` | The source of the `Utils` support libraries |

### Prerequisites

Codegen itself is a Java program, so you need a Java runtime. Each target
needs its own tool chain to compile or run the result. You only need the
tools for the targets you use.

| Target | Needs |
|--------|-------|
| C++ | A C++20 compiler and the `fmt` library (the script links with `-lfmt`) |
| Java | A JDK (`javac`, `java`) |
| JavaScript | Node.js. Programs that use `Utils` also need `npm install sprintf-js` in `test/` |
| Perl | Perl 5 |
| Python | Python 3. Programs that use `FRANGE` need `numpy` |
| Rust | `rustc` and `cargo`. The `test/rs_proj` project lists the crates the generated code uses |
| Swift | `swiftc`. The script builds the program together with `test/Utils.swift` |

The `Utils` files in `test/` are copies of the files in `utils/`.
`compile_all_utils.sh` refreshes them.

`compile_and_run.sh` finds `rustc` and `swiftc` on your `PATH`. For C++ it adds
the Homebrew `fmt` locations (`/opt/homebrew`) when they exist. If your
libraries live somewhere else, adjust the `cppflags` line near the top of the
script.

---

## 3. Program Structure and Style

### The shape of a program

```codegen
Pragma: ...                  (optional, before BeginProgram)

BeginProgram: Name
    ... global constants, functions, classes, enums ...
BeginMain:
    ... statements ...
EndMain
EndProgram
```

Global declarations go between `BeginProgram:` and `BeginMain:`. Functions,
classes and enums must be declared before `BeginMain:`.

### Pragmas

A pragma switches on a feature of the generator. Pragmas go at the top of the
file, before `BeginProgram:`.

| Pragma | Effect |
|--------|--------|
| `UseUtils` | Include the `Utils` support library. Many built-in functions need it. |
| `UseCmdArgs` | Enable command-line arguments (`ARGC`, `program_arg()`). |
| `UseUnicode` | Enable Unicode output. C++ and Perl need it to print non-ASCII text. |
| `DEBUG` | Generate assertions and `Debug:` statements (see [chapter 14](#14-errors-assertions-and-contracts)). |

A pragma can also have a value, such as `Pragma: MaxItems = 3`. Programs can
test pragmas with `BeginEval` (see [chapter 16](#16-handling-language-differences)).

### Comments

Codegen has two kinds of comments.

- `Comment:` and `BeginComment:`/`EndComment` pass through to the generated code.
- A `#` starts a Codegen comment. It is discarded and never reaches the
  generated code. A `#` comment can follow a statement on the same line.

```codegen
Comment: Pass-through comment appears in the generated code
# This Codegen comment never reaches the generated code
BeginProgram: GuideStructure

ScalarDecl: const <int> MAX_COUNT = 3     # inline Codegen comment

BeginComment:
Block comments are passed through too.
They may span several lines.
EndComment

BeginMain:
    PrintLine: "Max count is ", MAX_COUNT
EndMain
EndProgram
```

The generated Python keeps the pass-through comments and drops the `#`
comments:

```python
#!/usr/bin/env python3;
# Pass-through comment appears in the generated code

MAX_COUNT = 3

###############################################################################
# Block comments are passed through too.
# They may span several lines.
###############################################################################

# Begin Main
print("Max count is " + str(MAX_COUNT))
```

The generated C++ writes the same comments in C++ style:

```cpp
// Pass-through comment appears in the generated code
#undef NDEBUG

#include <iostream>
#include <string>

using namespace std;

static int const MAX_COUNT = 3;

/******************************************************************************
 * Block comments are passed through too.
 * They may span several lines.
 *****************************************************************************/

int main(int argc, char **argv) {
    cout << "Max count is " << MAX_COUNT << endl;
    return 0;
}
```

### Names

You choose names in your own style. The generator rewrites them to the
convention of each target. The function `firstSquares` from
[chapter 9](#9-functions) becomes:

| Target | Generated name |
|--------|----------------|
| C++, Perl, Python, Rust | `first_squares` |
| Java, JavaScript, Swift | `firstSquares` |

Constants such as `MAX_COUNT` stay upper case in most targets and become
`maxCount` in Swift. Because names can change, avoid giving two different
things names that map to the same identifier in one target. For example, a
class constant `MINIMUM_DEPOSIT` and a method `minimumDeposit()` collide in
Swift.

Some words are reserved by Codegen itself. For example, `in` is part of the
`BeginFor` syntax, so you cannot name a variable `in`.

---

## 4. Data Types and Variables

### Scalar types

| Type | Meaning |
|------|---------|
| `<int>` | Integer |
| `<long>` | 64-bit integer |
| `<int32>`, `<int64>` | Integers with an explicit width |
| `<uint>` | Unsigned integer (list sizes and indexes) |
| `<double>` | Double-precision floating point |
| `<bool>` | `true` or `false` |
| `<char>` | A single character, written `'A'` |
| `<string>` | A string, written `"text"` |

The remaining scalar types (`<byte>`, `<short>`, `<float>`, `<codepoint_t>` and
the file handle types) are listed in the language reference.

### Declaring variables

`ScalarDecl:` declares a scalar. Give a value with `=`. A declaration without
a value leaves the variable uninitialized. `Assign:` changes a value later.

```codegen
ScalarDecl: <type> name = value
ScalarDecl: const <type> NAME = value       # constant
ScalarDecl: <int> x = 1, y = 2, z = 3       # several at once
Assign: name = newValue
```

```codegen
BeginProgram: GuideTypes

BeginMain:
    ScalarDecl: <int> count = 42
    ScalarDecl: <long> big = 9000000000L
    ScalarDecl: <double> ratio = 0.75
    ScalarDecl: <bool> done = false
    ScalarDecl: <char> grade = 'A'
    ScalarDecl: <string> name = "Codegen"
    ScalarDecl: const <double> TAX_RATE = 0.0825
    ScalarDecl: <int> x = 1, y = 2, z = 3

    PrintLine: "count = ", count
    PrintLine: "big   = ", big
    PrintLine: "ratio = ", ratio
    PrintLine: "done  = ", done
    PrintLine: "grade = ", grade
    PrintLine: "name  = ", name
    PrintLine: "TAX_RATE = ", TAX_RATE
    PrintLine: "x, y, z = ", x, ", ", y, ", ", z

    Assign: count = count + 1
    Assign: done = true
    PrintLine: "count = ", count, ", done = ", done
EndMain
EndProgram
```

```text
count = 42
big   = 9000000000
ratio = 0.75
done  = false
grade = A
name  = Codegen
TAX_RATE = 0.0825
x, y, z = 1, 2, 3
count = 43, done = true
```

The output is the same in all seven targets. Booleans print as `true` and
`false` and a `<char>` prints its symbol as do `string`. If you want
`TRUE` and `FALSE` instead, wrap the boolean in `boolToString(...)`.

> **Portability: mixed number types.** Rust and Swift do not convert between
> integer and floating-point types automatically. Cast explicitly with
> `double(...)`, `long(...)` or `int(...)` when you mix them.
> `<int>` is the platform integer in Rust and Swift, so declare `<int32>` when
> a library function needs exactly 32 bits.

### Constants

`const` (or `final`) makes a variable read-only. Global constants are
declared between `BeginProgram:` and `BeginMain:`.

### Other kinds of variables

Lists, maps, tuples and objects have their own declaration statements. They
are covered in [chapter 10](#10-collections) and [chapter 12](#12-classes-and-objects).

---

## 5. Expressions and Operators

```codegen
Pragma: UseUtils

BeginProgram: GuideOperators

BeginMain:
    ScalarDecl: <int> a = 17
    ScalarDecl: <int> b = 5

    Comment: Arithmetic
    PrintLine: "a + b  = ", a + b
    PrintLine: "a - b  = ", a - b
    PrintLine: "a * b  = ", a * b
    PrintLine: "a / b  = ", format("{0:.2f}", a / b)
    PrintLine: "a // b = ", a // b
    PrintLine: "a % b  = ", a % b
    PrintLine: "2 ** 10 = ", 2 ** 10

    Comment: Compound assignment
    Assign: a += 3
    Assign: a *= 2
    PrintLine: "a = ", a

    Comment: Numeric and string comparison
    ScalarDecl: <string> s1 = "apple"
    ScalarDecl: <string> s2 = "banana"
    PrintLine: "a > b: ", boolToString(a > b)
    PrintLine: "a == b: ", boolToString(a == b)
    PrintLine: "s1 eq s2: ", boolToString(s1 eq s2)
    PrintLine: "s1 lt s2: ", boolToString(s1 lt s2)

    Comment: Logical operators
    PrintLine: "&&: ", boolToString(a > 10 && b > 10)
    PrintLine: "||: ", boolToString(a > 10 || b > 10)
    PrintLine: "!:  ", boolToString(!(a > 10))

    Comment: Bitwise operators
    ScalarDecl: <int> flags = 0x0F
    PrintLine: "flags & 0x3C = ", (flags & 0x3C)
    PrintLine: "flags | 0x30 = ", (flags | 0x30)
    PrintLine: "flags ^ 0xFF = ", (flags ^ 0xFF)
    PrintLine: "flags << 4    = ", (flags << 4)
    PrintLine: "flags >> 2    = ", (flags >> 2)

    Comment: Ternary operator
    ScalarDecl: <string> size = a > 20 ? "big" : "small"
    PrintLine: "size = ", size

    Comment: String concatenation
    ScalarDecl: <string> full = "Hello" &&& ", " &&& "World" &&& " #" &&& 42
    PrintLine: full
    Assign: full &&&= "!"
    PrintLine: full

    Comment: Regular expression match
    ScalarDecl: <string> word = "Codegen"
    PrintLine: "Starts with C: ", boolToString(word =~ qr/^C/)
    PrintLine: "Contains a digit: ", boolToString(word =~ qr/[0-9]/)
    PrintLine: "No digits: ", boolToString(word !~ qr/[0-9]/)

    Comment: Casts
    ScalarDecl: <double> pi = 3.99
    PrintLine: "int(pi) = ", int(pi)
    PrintLine: "double(a) / 4 = ", format("{0:.2f}", double(a) / 4.0)
EndMain
EndProgram
```

```text
a + b  = 22
a - b  = 12
a * b  = 85
a / b  = 3.40
a // b = 3
a % b  = 2
2 ** 10 = 1024
a = 40
a > b: TRUE
a == b: FALSE
s1 eq s2: FALSE
s1 lt s2: TRUE
&&: FALSE
||: TRUE
!:  FALSE
flags & 0x3C = 12
flags | 0x30 = 63
flags ^ 0xFF = 240
flags << 4    = 240
flags >> 2    = 3
size = big
Hello, World #42
Hello, World #42!
Starts with C: TRUE
Contains a digit: FALSE
No digits: TRUE
int(pi) = 3
double(a) / 4 = 10.00
```

### Arithmetic

| Operator | Meaning | Example (`a` = 17, `b` = 5) |
|----------|---------|------------------------------|
| `+` `-` `*` | Add, subtract, multiply | `a * b` is `85` |
| `/` | Division, always floating point | `a / b` is `3.4` |
| `//` | Integer division | `a // b` is `3` |
| `%` | Remainder | `a % b` is `2` |
| `**` | Power | `base ** 10` is `1024` |

Compound assignment (`+=`, `-=`, `*=`, `/=`, `%=`) works as in C.

### Comparison

Numbers use `==`, `!=`, `<`, `>`, `<=`, `>=`. Strings use word operators:
`eq`, `ne`, `lt`, `gt`, `le`, `ge`. This keeps string comparison explicit
in targets such as Perl where the two are different operations.

### Logical and bitwise operators

`&&`, `||` and `!` combine conditions. `&`, `|`, `^`, `~`, `<<`, `>>` and
`>>>` work on integers. `>>` is an arithmetic shift and `>>>` is a logical
shift.

### Ternary operator

`condition ? whenTrue : whenFalse` picks one of two values.

### String concatenation

`&&&` joins strings and converts numbers to text along the way:
`"Hello" &&& ", World #" &&& 42`. `&&&=` appends to a string variable.

### Casts

`int(x)`, `long(x)`, `double(x)` and `string(x)` convert between types.
`int(3.99)` is `3`.

### Regular expression operators

`text =~ qr/pattern/` is true when the pattern matches anywhere in `text`.
`text !~ qr/pattern/` is true when it does not. Both are shorthand for the
`match()` function ([chapter 11](#11-strings-and-characters)).

### Portability notes for expressions

> - Division with `/` always gives a floating-point result, so print it with
>   `format` (see [chapter 6](#6-output-and-formatting)).
> - Mixing `<int>` and `<double>` operands needs a cast (see
>   [chapter 4](#4-data-types-and-variables)).

---

## 6. Output and Formatting

`Print:` writes without a newline. `PrintLine:` adds one. Both accept a comma
separated list and write the values one after another.

For control over layout, use `format(...)`. It takes a template with
positional fields written as `{index:specification}` and returns a string.

```codegen
Pragma: UseUtils

BeginProgram: GuideOutput

BeginMain:
    ScalarDecl: const <string> item = "Widget"
    ScalarDecl: const <int> quantity = 12
    ScalarDecl: const <double> price = 3.5

    Print: "No newline, "
    Print: "so this continues the line"
    PrintLine:
    PrintLine: "Several ", "values ", "in one ", "statement: ", quantity
    PrintLine: "Tab\tseparated and a quote: \""

    PrintLine: format("{0} x {1} at {2:.2f} each", item, quantity, price)
    PrintLine: format("Total: {0:.2f}", double(quantity) * price)
    PrintLine: format("{1} comes before {0}", "world", "hello")

    Comment: Width, alignment and padding
    PrintLine: format("|{0:10s}|", item)
    PrintLine: format("|{0:<10s}|", item)
    PrintLine: format("|{0:>10s}|", item)
    PrintLine: format("|{0:^10s}|", item)
    PrintLine: format("|{0:*^10s}|", item)
    PrintLine: format("|{0:6d}|", quantity)
    PrintLine: format("|{0:06d}|", quantity)
    PrintLine: format("|{0:+d}|", quantity)

    Comment: Number bases and floating point styles
    PrintLine: format("hex {0:x}, HEX {0:X}, binary {0:b}, octal {0:o}", 255)
    PrintLine: format("prefixed {0:#x} {0:#b}", 255)
    PrintLine: format("{0:.3f} | {0:.1f} | {0:.0f}", 1234.5678)
    PrintLine: format("{0:10.2f}|", 3.14159)
EndMain
EndProgram
```

```text
No newline, so this continues the line
Several values in one statement: 12
Tab	separated and a quote: "
Widget x 12 at 3.50 each
Total: 42.00
hello comes before world
|Widget    |
|Widget    |
|    Widget|
|  Widget  |
|**Widget**|
|    12|
|000012|
|+12|
hex ff, HEX FF, binary 11111111, octal 377
prefixed 0xff 0b11111111
1234.568 | 1234.6 | 1235
      3.14|
```

### Format specifications

| Specification | Meaning |
|---------------|---------|
| `{0}` | The argument as it is |
| `{0:s}` `{0:d}` | A string, an integer |
| `{0:.2f}` | Floating point with 2 decimal places |
| `{0:10s}` `{0:6d}` | Minimum width |
| `{0:<10s}` `{0:>10s}` `{0:^10s}` | Left, right and center alignment |
| `{0:*^10s}` | Center and fill with `*` |
| `{0:06d}` | Zero padded |
| `{0:+d}` | Always show the sign |
| `{0:x}` `{0:X}` `{0:b}` `{0:o}` | Hexadecimal, binary, octal |
| `{0:#x}` `{0:#b}` | The same with a `0x` or `0b` prefix |

Arguments may appear in any order: `format("{1} comes before {0}", a, b)`.

> **Portability: floating-point output.** Printing a `<double>` directly gives
> `10.0` in some targets and `10` in others. Use `{0:.2f}` or a similar
> precision. A bare `{0:f}` or `{0:e}` also differs (JavaScript and Rust
> write the exponent and trailing zeros differently), so always give a
> precision.
>
> **Portability: mixed arithmetic.** In the example, `quantity * price` is
> written `double(quantity) * price` because Rust and Swift refuse to
> multiply an integer by a double.

A bare `PrintLine:` with no arguments prints only a newline, as the example
shows.

---

## 7. Making Decisions

### If, ElseIf and Else

```codegen
BeginIf: condition
    ...
ElseIf: condition
    ...
Else:
    ...
EndIf
```

### Switch

`BeginSwitch:` compares one value against several `Case:` labels. A label can
list more than one value. `Default:` handles everything else. A case does not
need a `Break:` at the end. The generator adds whatever the target needs.

```codegen
BeginProgram: GuideDecisions

BeginFunction: <string> describeTemperature(<int> degrees)
    ScalarDecl: <string> result = "mild"
    BeginIf: degrees < 0
        Assign: result = "freezing"
    ElseIf: degrees < 15
        Assign: result = "cold"
    ElseIf: degrees > 30
        Assign: result = "hot"
    Else:
        Assign: result = "mild"
    EndIf
    Return: toOwned(result)
EndFunction

BeginFunction: <string> dayType(<int> day)
    ScalarDecl: <string> result = ""
    BeginSwitch: day
        Case: 1, 7
            Assign: result = "weekend"
        Case: 2, 3, 4, 5, 6
            Assign: result = "weekday"
        Default:
            Assign: result = "invalid"
    EndSwitch
    Return: toOwned(result)
EndFunction

BeginMain:
    BeginFor: <int> t in IRANGE(-10, 40, 25)
        PrintLine: t, " degrees is ", describeTemperature(t)
    EndFor

    BeginFor: <int> d in IRANGE(0, 7, 1)
        PrintLine: "Day ", d, " is a ", dayType(d)
    EndFor

    Comment: Logical operators combine conditions
    ScalarDecl: <int> age = 25
    ScalarDecl: <bool> hasTicket = true
    BeginIf: age >= 18 && hasTicket
        PrintLine: "Admitted"
    Else:
        PrintLine: "Denied"
    EndIf
EndMain
EndProgram
```

```text
-10 degrees is freezing
15 degrees is mild
40 degrees is hot
Day 0 is a invalid
Day 1 is a weekend
Day 2 is a weekday
Day 3 is a weekday
Day 4 is a weekday
Day 5 is a weekday
Day 6 is a weekday
Day 7 is a weekend
Admitted
```

The functions `describeTemperature` and `dayType` return `toOwned(result)`.
In Rust a function that returns a string needs an owned `String`, and
`toOwned(...)` produces one. In the other targets it does nothing. You will
see the same call wherever a function returns a string variable.

---

## 8. Repeating Things

Codegen has five kinds of loop.

| Loop | Use |
|------|-----|
| `BeginFor: x in XRANGE(a, b)` | Count from `a` up to, but not including, `b` |
| `BeginFor: x in IRANGE(a, b)` | Count from `a` up to and including `b` |
| `BeginForEach: item in collection` | Visit every element of a list or string |
| `BeginWhile: condition` | Repeat while a condition is true |
| `BeginDoWhile:` ... `EndDoWhile: condition` | Run at least once, then repeat while true |

`XRANGE`, `IRANGE` and `FRANGE` (floating point) take an optional step as a
third argument, and the step may be negative. `FRANGE` always excludes
the end value.

```codegen
Pragma: UseUtils

BeginProgram: GuideLoops

BeginMain:
    PrintLine: "XRANGE(1, 5) excludes the end:"
    BeginFor: <int> i in XRANGE(1, 5)
        Print: i, " "
    EndFor
    PrintLine: ""

    PrintLine: "IRANGE(1, 5) includes the end:"
    BeginFor: <int> i in IRANGE(1, 5)
        Print: i, " "
    EndFor
    PrintLine: ""

    PrintLine: "IRANGE(10, 50, 10) steps by ten:"
    BeginFor: <int> i in IRANGE(10, 50, 10)
        Print: i, " "
    EndFor
    PrintLine: ""

    PrintLine: "IRANGE(5, 1, -1) counts down:"
    BeginFor: <int> i in IRANGE(5, 1, -1)
        Print: i, " "
    EndFor
    PrintLine: ""

    PrintLine: "FRANGE(0.0, 1.0, 0.25) uses doubles:"
    BeginFor: <double> x in FRANGE(0.0, 1.0, 0.25)
        Print: format("{0:.2f} ", x)
    EndFor
    PrintLine: ""

    PrintLine: "ForEach over a list:"
    ListDecl: [<string>] fruits := toOwned("apple"), toOwned("banana"), toOwned("cherry")
    BeginForEach: auto fruit in fruits
        PrintLine: "  ", fruit
    EndForEach

    PrintLine: "While loop:"
    ScalarDecl: <int> n = 1
    BeginWhile: n < 100
        Assign: n *= 3
        Print: n, " "
    EndWhile
    PrintLine: ""

    PrintLine: "Do-While runs at least once:"
    ScalarDecl: <int> countdown = 3
    BeginDoWhile:
        Print: countdown, " "
        Assign: countdown -= 1
    EndDoWhile: countdown > 0
    PrintLine: ""

    PrintLine: "Break stops a loop early:"
    BeginFor: <int> i in IRANGE(1, 20)
        BeginIf: i * i > 50
            Break
        EndIf
        Print: i, " "
    EndFor
    PrintLine: ""

    PrintLine: "Continue skips to the next pass:"
    BeginFor: <int> i in IRANGE(1, 8)
        BeginIf: i % 2 == 0
            Continue
        EndIf
        Print: i, " "
    EndFor
    PrintLine: ""

    PrintLine: "C-style for loop:"
    BeginFor: <int> i = 0; i < 10; i += 3
        Print: i, " "
    EndFor
    PrintLine: ""
EndMain
EndProgram
```

Output (identical in all seven targets):

```text
XRANGE(1, 5) excludes the end:
1 2 3 4
IRANGE(1, 5) includes the end:
1 2 3 4 5
IRANGE(10, 50, 10) steps by ten:
10 20 30 40 50
IRANGE(5, 1, -1) counts down:
5 4 3 2 1
FRANGE(0.0, 1.0, 0.25) uses doubles:
0.00 0.25 0.50 0.75
ForEach over a list:
  apple
  banana
  cherry
While loop:
3 9 27 81 243
Do-While runs at least once:
3 2 1
Break stops a loop early:
1 2 3 4 5 6 7
Continue skips to the next pass:
1 3 5 7
C-style for loop:
0 3 6 9
```

The C-style loop (`BeginFor: <int> i = 0; i < 10; i += 3`) works in every
target. Targets without a C-style `for` get a `while` loop.

### Notes on loops

- The loop variable can be declared inline: `<int> i in XRANGE(...)`, or with
  `auto` to let the target infer the type.
- Use `<uint>` for loop variables that index a list. Rust refuses to index a
  list with a signed integer.
- `Break:` leaves the innermost loop and `Continue:` skips to the next pass.

> **Portability: `FRANGE` in Python.** The generated Python uses `numpy`, so
> install it (`pip install numpy`) before you run a program that uses `FRANGE`.

---

## 9. Functions

### Defining and calling

```codegen
BeginFunction: returnType name(type1 arg1, type2 arg2)
    ...
    Return: value
EndFunction
```

A function that returns nothing uses the return type `void`. Call a function
for its effect with `Statement:`. Call it for its value by using it inside an
expression.

```codegen
Pragma: UseUtils

BeginProgram: GuideFunctions

Comment: A function that returns a value
BeginFunction: <int> square(<int> x)
    Return: x * x
EndFunction

Comment: A recursive function
BeginFunction: <long> factorial(<int> n)
    BeginIf: n <= 1
        Return: 1L
    EndIf
    Return: long(n) * factorial(n - 1)
EndFunction

Comment: A void function has no return value
BeginFunction: void greet(<string> name)
    PrintLine: "Hello, ", name, "!"
EndFunction

Comment: Functions can take lists and return new lists
BeginFunction: [<int>] doubled([<int>] values)
    ListDecl: [<int>] result
    BeginForEach: auto v in values
        Statement: push(result, v * 2)
    EndForEach
    Return: result
EndFunction

Comment: inout lets a function change a list that the caller owns
BeginFunction: void doubleAll(inout [<int>] values)
    BeginFor: <uint> i in XRANGE(0, listsize(values))
        Assign: values[i] = values[i] * 2
    EndFor
EndFunction

Comment: A function can return a list
BeginFunction: [<int>] firstSquares(<int> count)
    ListDecl: [<int>] result
    BeginFor: <int> i in IRANGE(1, count)
        Statement: push(result, square(i))
    EndFor
    Return: result
EndFunction

BeginFunction: <int> sum([<int>] values)
    ScalarDecl: <int> total = 0
    BeginForEach: auto v in values
        Assign: total += v
    EndForEach
    Return: total
EndFunction

BeginMain:
    PrintLine: "square(7) = ", square(7)
    PrintLine: "factorial(10) = ", factorial(10)
    Statement: greet("Codegen")

    ListDecl: [<int>] squares = firstSquares(6)
    PrintLine: "Squares: ", listToString(squares)
    PrintLine: "Sum: ", sum(ref(squares))
    ListDecl: [<int>] twice = doubled(ref(squares))
    PrintLine: "Doubled: ", listToString(twice)
    Statement: doubleAll(&squares)
    PrintLine: "Doubled in place: ", listToString(squares)
EndMain
EndProgram
```

```text
square(7) = 49
factorial(10) = 3628800
Hello, Codegen!
Squares: [1, 4, 9, 16, 25, 36]
Sum: 91
Doubled: [2, 8, 18, 32, 50, 72]
Doubled in place: [2, 8, 18, 32, 50, 72]
```

### Passing and returning collections

A function can take a list or map as an argument and return one. The
repository's examples pass such arguments as `ref(list)`, so that Rust
borrows the list instead of moving it. In the other targets `ref` does
nothing.

### Returning several values

A function can return a tuple (see [chapter 10](#10-collections)) to give back
more than one value.

### Output parameters

An `inout` parameter lets a function change the caller's variable. Write
`inout` before the type in the function, and write `&` before the variable in
the call, as `doubleAll(&squares)` does in the example.

| Parameter type | Targets |
|----------------|---------|
| List, map | All seven |
| Number, string, boolean | C++, Perl, Rust and Swift. <br>Java, JavaScript and Python can't pass these by reference, so the generator stops with an error. You should simply return the new value instead of a reference. |

### Other kinds of functions

These forms are described in the language reference. They were not run for
this guide, so test them in your own targets.

*Syntax only:*

```codegen
BeginFunction: static void helper(<int> n)               # static function
BeginFunction: void printAll(<string> first, ...)        # variadic
BeginFunction: void bump(inout <int> n)                  # inout number: C++, Perl, Rust, Swift
BeginFunction: async void readIt(<string> p) throws <io_exception>
```

---

## 10. Collections

### Lists

A list holds values of one type. It grows when you `push`.

```codegen
ListDecl: [<int>] primes := 2, 3, 5, 7, 11      # initialized
ListDecl: [<string>] words                      # empty, can grow
ListDecl: [<double>] zeros[3]                   # fixed size
```

Indexes start at 0.

```codegen
Pragma: UseUtils

BeginProgram: GuideLists

BeginMain:
    Comment: An initialized list, an empty list, and a fixed-size list
    ListDecl: [<int>] primes := 2, 3, 5, 7, 11
    ListDecl: [<string>] words
    ListDecl: [<double>] zeros[3]

    PrintLine: "primes: ", listToString(primes)
    PrintLine: "size: ", listsize(primes)
    PrintLine: "first: ", primes[0], ", last: ", primes[listsize(primes) - 1]

    Statement: push(primes, 13)
    Assign: primes[0] = 1
    PrintLine: "after push and assign: ", listToString(primes)
    PrintLine: "contains 7? ", boolToString(listContains(primes, 7))
    PrintLine: "popped: ", pop(primes)
    PrintLine: "front: ", front(primes), ", back: ", back(primes)

    Statement: push(words, "pear")
    Statement: push(words, "apple")
    Statement: push(words, "fig")
    PrintLine: "words: ", listToString(words)
    PrintLine: "empty? ", boolToString(isEmptyList(words))

    BeginFor: <uint> i in XRANGE(0, listsize(words))
        PrintLine: i, ": ", words[i]
    EndFor

    ListDecl: [<int>] jumbled := 5, 3, 9, 1
    ListDecl: [<int>] ordered = sort(jumbled)
    PrintLine: "sorted copy: ", listToString(ordered)

    BeginForEach: auto p in primes
        Print: p * p, " "
    EndForEach
    PrintLine: ""
EndMain
EndProgram
```

```text
primes: [2, 3, 5, 7, 11]
size: 5
first: 2, last: 11
after push and assign: [1, 3, 5, 7, 11, 13]
contains 7? TRUE
popped: 13
front: 1, back: 11
words: ["pear", "apple", "fig"]
empty? FALSE
0: pear
1: apple
2: fig
sorted copy: [1, 3, 5, 9]
1 9 25 49 121
```

| Function | Result |
|----------|--------|
| `listsize(list)` | Number of elements |
| `push(list, value)` | Append |
| `pop(list)` | Remove and return the last element |
| `front(list)`, `back(list)` | First and last element |
| `listContains(list, value)` | True if the value is present |
| `sort(list)` | A sorted copy (`sortNumeric` sorts numerically) |
| `isEmptyList(list)` | True if the list is empty |
| `listToString(list)` | The list as text, such as `[2, 3, 5]` |

### Maps

A map associates keys with values. Write the key and value types in braces.

```codegen
MapDecl: {<string>|<int>} ages
Assign: ages{string("Alice")} = 30        # store
ages{"Alice"}!                            # fetch (the ! unwraps the result)
```

```codegen
Pragma: UseUtils

BeginProgram: GuideMaps

BeginMain:
    MapDecl: {<string>|<int>} ages
    MapDecl: {<string>|<double>} prices

    Assign: ages{string("Alice")} = 30
    Assign: ages{string("Bob")} = 25
    Assign: ages{string("Carol")} = 41
    Assign: prices{string("tea")} = 2.5

    PrintLine: "ages has ", mapsize(ages), " entries"
    PrintLine: "Alice is ", ages{"Alice"}!
    PrintLine: "tea costs ", format("{0:.2f}", prices{"tea"}!)

    Comment: Update a value by assigning to the same key
    Assign: ages{string("Alice")} = ages{"Alice"}! + 1
    PrintLine: "Alice is now ", ages{"Alice"}!

    Comment: Asking for a missing key gives an optional with no value
    BeginIf: isNull(ages{"Zed"})
        PrintLine: "Zed is not in the map"
    EndIf

    Comment: Map order differs between languages, so ask for sorted keys when order matters
    ListDecl: [<string>] sortedNames = sortedKeys(ages)
    PrintLine: "sorted keys: ", listToString(sortedNames)

    Comment: Visit every key
    ListDecl: [<string>] names = mapkeysAsList(ages)
    PrintLine: "key count: ", listsize(names)
    ScalarDecl: <int> total = 0
    BeginForEach: <string> name in names
        Assign: total += ages{toSlice(name)}!
    EndForEach
    PrintLine: "sum of ages: ", total
EndMain
EndProgram
```

```text
ages has 3 entries
Alice is 30
tea costs 2.50
Alice is now 31
Zed is not in the map
sorted keys: ["Alice", "Bob", "Carol"]
key count: 3
sum of ages: 97
```

Looking up a key gives an optional value, because the key might be missing.
`isNull(ages{"Zed"})` is true when the key is not in the map. The `!` unwraps
a value, which is safe when you know the key exists. The examples write
`string("Alice")` for a key that is stored, so that every target gets a
`string` and not a literal. When the key is in a variable, they write
`ages{toSlice(name)}!`. `toSlice` is for Rust and does nothing elsewhere.

To test for a key or remove one, use `mapContains` and `mapRemove`:

```codegen
Pragma: UseUtils

BeginProgram: GuideMapKeys

BeginMain:
    MapDecl: {<string>|<int>} stock
    Assign: stock{string("apples")} = 10
    Assign: stock{string("pears")} = 4

    PrintLine: "has apples? ", boolToString(mapContains(stock, "apples"))
    PrintLine: "has plums? ", boolToString(mapContains(stock, "plums"))
    Statement: mapRemove(stock, "pears")
    PrintLine: "after removing pears: ", mapsize(stock), " entry"
    PrintLine: "is empty? ", boolToString(isEmptyMap(stock))
    Statement: clearMap(stock)
    PrintLine: "after clearing, is empty? ", boolToString(isEmptyMap(stock))
EndMain
EndProgram
```

```text
has apples? TRUE
has plums? FALSE
after removing pears: 1 entry
is empty? FALSE
after clearing, is empty? TRUE
```

| Function | Result |
|----------|--------|
| `mapsize(map)` | Number of entries |
| `mapkeysAsList(map)` | The keys as a list, in no particular order |
| `sortedKeys(map)` | The keys as a sorted list |
| `mapContains(map, key)` | True if the key is present |
| `mapRemove(map, key)` | Delete an entry |
| `isEmptyMap(map)`, `clearMap(map)` | Test for an empty map, remove all entries |

> **Portability: map order.** The order of keys differs between targets, so
> never depend on it. Use `sortedKeys(map)` when you need a fixed order.

### Tuples

A tuple is a small fixed group of values that can have different types. Tuples
are read-only. Elements are numbered from 1 and written `tuple«1»`.

```codegen
Pragma: UseUtils

BeginProgram: GuideTuples

Comment: A function can return several values as a tuple
BeginFunction: «<int>|<int>» divide(<int> a, <int> b)
    TupleDecl: final «<int>|<int>» result := a // b, a % b
    Return: result
EndFunction

BeginMain:
    TupleDecl: «<string>|<int>» person := o"Alice", 30
    PrintLine: "name: ", person«1»
    PrintLine: "age:  ", person«2»
    PrintLine: tupleToString(person)

    TupleDecl: «<int>|<int>» qr = divide(17, 5)
    PrintLine: "17 / 5 = ", qr«1», " remainder ", qr«2»

    ScalarDecl: <int> quotient = 0, remainder = 0
    UnpackTuple: divide(100, 7) -> quotient, remainder
    PrintLine: "100 / 7 = ", quotient, " remainder ", remainder
EndMain
EndProgram
```

```text
name: Alice
age:  30
<"Alice", 30>
17 / 5 = 3 remainder 2
100 / 7 = 14 remainder 2
```

`UnpackTuple:` copies the elements into separate variables. The tuple can be a
variable or a function call.

The `o"Alice"` literal in the example marks the string as owned. Rust needs
this because a tuple must own its strings. You can also write
`toOwned("Alice")`.

### Optionals

Add `?` to a type to say that a value might be missing: `<int>?`,
`<string>?`, `[<int>]?`. Add `!` after an expression to unwrap an optional.
`isNull(x)` tests for a missing value.

Optionals appear mainly as the result of a map lookup, as in the map example
above, and as the line read from a file in Python and Swift (see
[chapter 15](#15-input-command-line-arguments-and-files)).

---

## 11. Strings and Characters

A `<string>` holds text. Concatenate with `&&&`, compare with `eq`, `ne`, `lt`
and the other word operators, and use functions for everything else.

```codegen
Pragma: UseUtils

BeginProgram: GuideStrings

BeginMain:
    ScalarDecl: <string> text = "  Hello, Codegen World!  "
    ScalarDecl: <string> trimmed = trim(text)

    PrintLine: "[", trimmed, "]"
    PrintLine: "length: ", strlen(trimmed)
    PrintLine: "upper:  ", toupper(trimmed)
    PrintLine: "lower:  ", tolower(trimmed)
    PrintLine: "substr(0, 5): ", substr(trimmed, 0, 5)
    PrintLine: "prefix(5): ", prefix(trimmed, 5)
    PrintLine: "suffix(6): ", suffix(trimmed, 6)
    PrintLine: "repeated: ", repeatString(trimmed, 2)

    Comment: find() returns the index, or STRING_NOT_FOUND
    PrintLine: "find Codegen: ", find(trimmed, "Codegen")
    PrintLine: "find Python:  ", find(trimmed, "Python")
    ScalarDecl: <bool> hasPython = find(trimmed, "Python") != STRING_NOT_FOUND
    PrintLine: "contains Python? ", hasPython

    Comment: Split a string into a list and join it back together
    ListDecl: [<string>] parts = split("red,green,blue", qr/,/)
    PrintLine: "parts: ", listToString(parts)
    PrintLine: "part count: ", listsize(parts)
    PrintLine: "joined: ", join(" | ", parts)

    Comment: Comparing strings
    PrintLine: "eq: ", "abc" eq "abc", ", lt: ", "abc" lt "abd"

    Comment: Characters
    ScalarDecl: <char> c = char_at(trimmed, 7)
    PrintLine: "char at 7: ", c
    PrintLine: "isalpha: ", isalpha(c), ", isdigit: ", isdigit(c), ", isupper: ", isupper(c)

    Comment: Converting between strings and numbers
    ScalarDecl: <int32> n = stoi_w_default("42", 0)
    ScalarDecl: <int32> bad = stoi_w_default("oops", -1)
    PrintLine: "n + 1 = ", n + 1, ", bad = ", bad
    PrintLine: "as string: ", string(n * 2)
EndMain
EndProgram
```

```text
[Hello, Codegen World!]
length: 21
upper:  HELLO, CODEGEN WORLD!
lower:  hello, codegen world!
substr(0, 5): Hello
prefix(5): Hello
suffix(6): World!
repeated: Hello, Codegen World!Hello, Codegen World!
find Codegen: 7
find Python:  -1
contains Python? false
parts: ["red", "green", "blue"]
part count: 3
joined: red | green | blue
eq: true, lt: true
char at 7: C
isalpha: true, isdigit: false, isupper: true
n + 1 = 43, bad = -1
as string: 84
```

| Function | Result |
|----------|--------|
| `strlen(s)` | Number of characters |
| `trim(s)`, `rtrim(s)` | Remove surrounding white space |
| `repeatString(s, n)` | `s` repeated `n` times |
| `join(sep, list)` | Join a list of strings with a separator |
| `char_at(s, i)` | The character at index `i` |
| `isalpha(c)`, `isdigit(c)`, `isupper(c)` | Character tests (also `isalnum`, `islower`, `isspace`, `ispunct`) |
| `toupper(s)`, `tolower(s)` | Change case |
| `substr(s, start, end)` | Characters from `start` up to `end` |
| `prefix(s, n)`, `suffix(s, n)` | First and last `n` characters |
| `find(s, text)` | Index of the first match, or `STRING_NOT_FOUND` (`-1`) |
| `split(s, qr/,/)` | A list of pieces |
| `stoi_w_default(s, d)` | Convert to an integer, or use `d` when it is not a number |
| `string(n)` | Convert a number to text |

`stoi(s)`, `stol(s)` and `stod(s)` convert text to a number but throw an
exception when the text is not a number. Call them inside a `BeginTry` block
(see [chapter 14](#14-errors-assertions-and-contracts)), or use the
`..._w_default` versions.

Indexes start at 0. A `<char>` joins a string and prints like any other value.

### Regular expressions

A regular expression is written `qr/pattern/` and can end with flags: `i`
ignores case and `g` finds every match. The `=~` and `!~` operators and the
functions below use them.

```codegen
Pragma: UseUtils

BeginProgram: GuideRegex

BeginMain:
    ScalarDecl: const <string> s = "Four score and seven years ago..."

    PrintLine: "match score:  ", boolToString(match(s, qr/score/))
    PrintLine: "match SCORE:  ", boolToString(match(s, qr/SCORE/))
    PrintLine: "match SCORE (ignore case): ", boolToString(match(s, qr/SCORE/i))
    PrintLine: "replace dots: ", replaceAll(s, qr/\./g, "!")
    PrintLine: "words: ", listToString(findAll(s, qr/\w+/g))
    PrintLine: "split on spaces: ", listToString(split(s, qr/ /))
EndMain
EndProgram
```

```text
match score:  TRUE
match SCORE:  FALSE
match SCORE (ignore case): TRUE
replace dots: Four score and seven years ago!!!
words: ["Four", "score", "and", "seven", "years", "ago"]
split on spaces: ["Four", "score", "and", "seven", "years", "ago..."]
```

| Function | Result |
|----------|--------|
| `match(s, regex)` | True if the pattern matches anywhere |
| `findFirst(s, regex)` | List of the first match and its groups |
| `findAll(s, regex)` | List of all matches |
| `replaceFirst(s, regex, text)` | Replace the first match |
| `replaceAll(s, regex, text)` | Replace every match |
| `split(s, regex)` | Split into a list |

> **Portability: regular expressions.** JavaScript and Perl need the `g` flag
> on the patterns given to `findAll` and `replaceAll`. Swift needs
> `Pragma: UseUtils` for any of these functions.

---

## 12. Classes and Objects

A class groups data with the functions that use it.

```codegen
BeginClass: Name
Private:
    ... fields ...
Public:
    BeginFunction: void __INIT(...)       # constructor
    ...
EndClass
```

- `Private:`, `Protected:` and `Public:` start a section of members.
- The constructor is always called `__INIT`.
- Inside a class, write a field by its plain name, or as `this.name` on the
  left of an assignment.
- `static` members belong to the class. Access them with `ClassName::member`.
  Read and change a `static` number with the atomic functions `loadAtomic`,
  `storeAtomic` and `addAtomic`, because Rust keeps such values in atomics.
  The other targets treat these functions as plain reads and writes.
- `UserTypeDecl: ≤Account≥ a = new Account(...)` creates an object.
- `Statement: a.deposit(5.0)` calls a method. `a.getBalance()` inside an
  expression returns a value.

```codegen
Pragma: UseUtils

BeginProgram: GuideClasses

BeginClass: Account
Private:
    ScalarDecl: <string> owner
    ScalarDecl: <double> balance
    ScalarDecl: static <int> accountCount = 0

Public:
    ScalarDecl: static const <double> MINIMUM_DEPOSIT = 1.0

    # The constructor is always named __INIT
    BeginFunction: void __INIT(<string> owner, <double> openingBalance)
        Assign: this.owner = owner
        Assign: this.balance = openingBalance
        Statement: addAtomic(Account::accountCount, 1)
    EndFunction

    BeginFunction: <string> getOwner()
        Return: this.owner
    EndFunction

    BeginFunction: <double> getBalance()
        Return: this.balance
    EndFunction

    BeginFunction: void deposit(<double> amount)
        BeginIf: amount >= Account::MINIMUM_DEPOSIT
            Assign: this.balance = this.balance + amount
        EndIf
    EndFunction

    BeginFunction: <string> toString()
        Return: this.owner &&& ": " &&& format("{0:.2f}", this.balance)
    EndFunction

    BeginFunction: static <int> getAccountCount()
        Return: loadAtomic(Account::accountCount)
    EndFunction

    BeginFunction: static <double> getMinimumDeposit()
        Return: Account::MINIMUM_DEPOSIT
    EndFunction
EndClass

BeginMain:
    UserTypeDecl: ≤Account≥ first = new Account("Alice", 100.0)
    UserTypeDecl: ≤Account≥ second = new Account("Bob", 25.5)

    Statement: first.deposit(50.0)
    Statement: second.deposit(0.25)
    PrintLine: first.toString()
    PrintLine: second.toString()
    PrintLine: "Owner of first: ", first.getOwner()
    PrintLine: "Accounts opened: ", Account::getAccountCount()
    PrintLine: "Minimum deposit: ", format("{0:.2f}", Account::getMinimumDeposit())
EndMain
EndProgram
```

```text
Alice: 150.00
Bob: 25.50
Owner of first: Alice
Accounts opened: 2
Minimum deposit: 1.00
```

> **Portability: classes.**
> - Wrap a string you store or return in `toOwned(...)` when it is not a
>   plain variable. Rust needs an owned copy.
> - A class constant `MINIMUM_DEPOSIT` becomes `minimumDeposit` in Swift, so a
>   method with that name collides with it. The example calls the method
>   `getMinimumDeposit`.

### Inheritance

`BeginClass: Square extends Shape` makes `Square` a subclass of `Shape`. The
subclass inherits the fields and methods of its parent and can redefine
methods. `implements` lists interfaces for the targets that have them.

```codegen
Pragma: UseUtils

BeginProgram: GuideInheritance

BeginClass: Shape
Protected:
    ScalarDecl: <double> size

Public:
    BeginFunction: void __INIT()
        Assign: this.size = 1.0
    EndFunction

    BeginFunction: <double> area()
        Return: 0.0
    EndFunction

    BeginFunction: <string> label()
        Return: "shape"
    EndFunction

    BeginFunction: <double> getSize()
        Return: size
    EndFunction
EndClass

BeginClass: Square extends Shape
Private:
    ScalarDecl: <int> sides

Public:
    BeginFunction: void __INIT(<int> sideCount, <double> side)
        Assign: this.sides = sideCount
        Assign: this.size = side
    EndFunction

    Comment: Redefining a method in the derived class overrides it
    BeginFunction: <double> area()
        Return: size * size
    EndFunction

    BeginFunction: <int> getSides()
        Return: sides
    EndFunction
EndClass

BeginMain:
    UserTypeDecl: ≤Square≥ sq = new Square(4, 3.0)
    PrintLine: sq.label(), " with ", sq.getSides(), " sides"
    PrintLine: "size ", format("{0:.1f}", sq.getSize()), ", area ", format("{0:.1f}", sq.area())
EndMain
EndProgram
```

```text
shape with 4 sides
size 3.0, area 9.0
```

- Declare the parent class before the subclass.
- Fields in the parent that the subclass needs should be declared `Protected:`.
- The parent constructor runs first, with no arguments. Give the parent a
  constructor that needs no arguments.
- Rust has no class inheritance, so the Rust generator stops with the message
  `Rust does not support class inheritance`. Leave inheritance out of programs
  that must run in Rust.
- `implements` is described in the language reference but was not run for
  this guide. It becomes `implements` in Java, extra base classes in C++ and
  Python, protocols in Swift, and nothing in JavaScript and Perl.

---

## 13. Enumerations

An enumeration is a type with a fixed set of named values.

```codegen
BeginEnum: Color := RED, GREEN, BLUE
BeginEnum: Level := LOW = 1, MEDIUM = 5, HIGH = 10
```

Write an enum type as `≤Color≥` and a value as `Color::GREEN`. Enum values
compare with `==` and work in `BeginSwitch` statements.

```codegen
Pragma: UseUtils

BeginProgram: GuideEnums

BeginEnum: Color := RED, GREEN, BLUE
BeginEnum: Level := LOW = 1, MEDIUM = 5, HIGH = 10

BeginFunction: <string> describe(≤Color≥ c)
    ScalarDecl: <string> result = ""
    BeginSwitch: c
        Case: Color::RED
            Assign: result = "warm"
        Case: Color::GREEN
            Assign: result = "natural"
        Case: Color::BLUE
            Assign: result = "cool"
    EndSwitch
    Return: toOwned(result)
EndFunction

BeginMain:
    UserTypeDecl: ≤Color≥ favorite = Color::GREEN
    PrintLine: "favorite: ", enumToString(favorite)
    ScalarDecl: <string> favoriteName = enumToString(favorite)
    PrintLine: "name has ", strlen(favoriteName), " letters"
    PrintLine: "described as: ", describe(favorite)

    BeginIf: favorite == Color::GREEN
        PrintLine: "It is green"
    EndIf

    UserTypeDecl: ≤Level≥ level = Level::MEDIUM
    ScalarDecl: <int> mediumValue = enumToInt(level)
    ScalarDecl: <int> highValue = enumToInt(Level::HIGH)
    PrintLine: "MEDIUM has value ", mediumValue
    PrintLine: "HIGH has value ", highValue
EndMain
EndProgram
```

```text
favorite: GREEN
name has 5 letters
described as: natural
It is green
MEDIUM has value 5
HIGH has value 10
```

`enumToInt(value)` gives the number of an enum value. The reference also
describes `intToEnum("Level", 5)` to convert back, which was not run for this
guide. `enumToString(value)` gives the name exactly as you wrote it in
`BeginEnum:`, in every target. To print a different text, map the value with a
`BeginSwitch`, as `describe` does above.

> **Portability: enums.** In Rust, store `enumToInt(...)` in a variable before
> you print it, as the example does with `mediumValue`.

---

## 14. Errors, Assertions and Contracts

### Exceptions

A function that can fail says so with `throws` and signals the failure with
`Throw:`. The caller wraps the call in `BeginTry:` and uses `CanThrow:` for
each statement that may throw.

```codegen
Pragma: UseUtils

BeginProgram: GuideErrors

BeginFunction: <int> safeDivide(<int> a, <int> b) throws <runtime_exception>
    BeginIf: b == 0
        Throw: <runtime_exception> : "Division by zero"
    EndIf
    Return: a // b
EndFunction

BeginMain:
    BeginTry:
        ScalarDecl: <int> good = 0
        CanThrow: good = safeDivide(84, 2)
        PrintLine: "84 / 2 = ", good
        ScalarDecl: <int> bad = 0
        CanThrow: bad = safeDivide(1, 0)
        PrintLine: "This line is never reached"
    Catch: <runtime_exception> ex
        PrintLine: "Caught a runtime exception"
        PrintLine: "Message: ", exception_msg(ex)
    Catch: ...
        PrintLine: "Caught something else"
    EndTry
    PrintLine: "Program continues"
EndMain
EndProgram
```

```text
84 / 2 = 42
Caught a runtime exception
Message: Division by zero
Program continues
```

```codegen
BeginTry:
    ... statements, with CanThrow: on those that may throw ...
Catch: <exception_type> name
    ... handler ...
Catch: ...
    ... handler for anything else ...
EndTry
```

`exception_msg(ex)` returns the message. Its text depends on the target,
because each language adds its own exception class name:

| Target | `exception_msg(ex)` |
|--------|---------------------|
| Python, Rust | `Division by zero` |
| C++ | `St13runtime_error: Division by zero` |
| Java | `RuntimeException: Division by zero` |
| JavaScript | `RuntimeError: Division by zero` |
| Perl | `Division by zero at GuideErrors.pl line 12.` |
| Swift | `RuntimeError Division by zero` |

> **Portability: exceptions.**
> - Rust and Swift require every `BeginTry` to handle all error types. Always
>   end the list of `Catch:` clauses with the catch-all `Catch: ...`.
> - Print your own message text if you need identical output everywhere.
> - Some targets lack `finally`. The reference describes `BeginFinally:` and
>   `EndFinally`, which you can use inside `BeginTry:` with a `BeginEval`
>   guard (see [chapter 16](#16-handling-language-differences)). It was not
>   run for this guide.

### Assertions and contracts

| Statement | Use |
|-----------|-----|
| `Assertion: condition : "message"` | Check something that must be true here |
| `Precondition: condition : "message"` | Check the arguments at the top of a function |
| `Postcondition: condition : "message"` | Check the result before it is returned |
| `Invariant: condition : "message"` | State a fact that holds throughout a loop or class |

The message is optional. These statements are generated only when the program
has `Pragma: DEBUG`. Without it, they are left out and the program behaves as
if they were not there.

```codegen
Pragma: DEBUG
Pragma: UseUtils

BeginProgram: GuideAssertions

BeginFunction: <double> reciprocal(<double> x)
    Precondition: x != 0.0 : "x must not be zero"
    ScalarDecl: <double> result = 1.0 / x
    Postcondition: result != 0.0 : "result must not be zero"
    Return: result
EndFunction

BeginMain:
    ScalarDecl: <double> r = reciprocal(4.0)
    Assertion: r == 0.25 : "reciprocal(4) should be 0.25"
    PrintLine: "reciprocal(4) = ", format("{0:.2f}", r)

    ScalarDecl: <double> bad = reciprocal(0.0)
    PrintLine: "This line is never reached"
EndMain
EndProgram
```

The first call passes. The second call stops the program. The message and
format of the failure depend on the target:

```text
reciprocal(4) = 0.25
Precondition failed: x must not be zero, File: GuideAssertions.cpp Line: 12.
```

*Java:*

```text
Exception in thread "main" java.lang.AssertionError: x must not be zero
	at GuideAssertions.reciprocal(GuideAssertions.java:6)
```

*Rust:*

```text
thread 'main' panicked at src/bin/GuideAssertions.rs:8:5:
x must not be zero
```

Java needs the `-ea` flag to enable assertions. `compile_and_run.sh` supplies
it. `Invariant:` was not run for this guide.

---

## 15. Input, Command-Line Arguments and Files

### Command-line arguments

Add `Pragma: UseCmdArgs` to receive arguments.

| Name | Meaning |
|------|---------|
| `ARGC` | The number of arguments |
| `program_arg(n)` | Argument number `n` (counting from 1) |
| `program_args_equal(n)` | True if there are exactly `n` arguments |
| `program_args_equal_or_more(n)` | True if there are at least `n` |
| `exit(code)` | End the program with a return code |

```codegen
Pragma: UseCmdArgs
Pragma: UseUtils

BeginProgram: GuideArgs

BeginMain:
    PrintLine: "Number of arguments: ", ARGC
    BeginIf: program_args_equal_or_more(1)
        PrintLine: "First argument: ", program_arg(1)
    Else:
        PrintLine: "Usage: GuideArgs name [name ...]"
        Statement: exit(1)
    EndIf

    BeginFor: <uint> i in IRANGE(1, ARGC)
        PrintLine: "Hello, ", program_arg(i), "!"
    EndFor
EndMain
EndProgram
```

Run it with `./compile_and_run.sh GuideArgs py Ann Bob`:

```text
Number of arguments: 2
First argument: Ann
Hello, Ann!
Hello, Bob!
```

Without arguments it prints the usage line and exits with code 1.

### Reading from the keyboard

`prompt("text")` prints a prompt and returns the line that the user typed.

```codegen
Pragma: UseUtils

BeginProgram: GuideInput

BeginMain:
    ScalarDecl: <string> name = prompt("What is your name? ")
    ScalarDecl: <string> answer = prompt("Enter a whole number: ")
    ScalarDecl: <int32> number = stoi_w_default(answer, 0)
    PrintLine: ""
    PrintLine: "Hello, ", name, "! Twice your number is ", number * 2
EndMain
EndProgram
```

Typing `Ann` and `21` gives:

```text
What is your name? Ann
Enter a whole number: 21
Hello, Ann! Twice your number is 42
```

To read until the input ends, use `getline` (see the next section). The loop
differs by target.

### Writing a file

File access can fail, so any function that touches a file declares
`throws <io_exception>`. In JavaScript, file operations are asynchronous, so
the function is also marked `async` and the call is written `await`. Other
targets ignore `async` and `await`.

```codegen
Pragma: UseUtils

BeginProgram: GuideFiles

BeginFunction: async void writeDemo(<string> filename) throws <io_exception>
    ScalarDecl: <ofilehandle> outfile
BeginEval: language =~ m/pl/
    Statement: openFileWrite(outfile, filename)
ElseEval
    Assign: outfile = openFileWrite(filename)
EndEval
    Statement: printLine("first line", outfile)
    Statement: printLine("second line", outfile)
    Statement: close(outfile)
EndFunction

BeginMain:
    BeginTry:
        CanThrow: await writeDemo("guide_files_demo.txt")
        PrintLine: "Wrote the file"
    Catch: <io_exception> ex
        PrintLine: "Could not write the file"
    Catch: ...
        PrintLine: "Something else went wrong"
    EndTry
EndMain
EndProgram
```

```text
Wrote the file
```

The program creates `guide_files_demo.txt` with two lines. The `BeginEval`
block is needed because Perl opens a file into an existing handle, while the
other targets return a new handle from `openFileWrite`. Chapter 16 explains
`BeginEval`.

### Reading a file line by line

Reading until the end of the file is where the targets differ most. Python
and Swift loop with an optional line. The other targets read into a plain
string and test the result of `getline`.

```codegen
Pragma: UseUtils

BeginProgram: GuideReadFile

BeginFunction: async void readDemo(<string> filename) throws <io_exception>
    ScalarDecl: <ifilehandle> infile
BeginEval: language =~ m/pl/
    Statement: openFileRead(infile, filename)
ElseEval
    Assign: infile = openFileRead(filename)
EndEval
    ScalarDecl: <int32> count = 0
BeginEval: language =~ m/py|swift/
    ScalarDecl: <string>? line
    BeginFor: getline(line, infile); line != EOF; getline(line, infile)
        Assign: count += 1
        PrintLine: count, ": ", line!
    EndFor
ElseEval
    ScalarDecl: <string> line = ""
    BeginWhile: getline(line, infile)
        Assign: count += 1
        Assign: line = rtrim(line)
        PrintLine: count, ": ", line
BeginEval: language =~ m/rs/
        Statement: line.clear()
EndEval
    EndWhile
EndEval
    Statement: close(infile)
EndFunction

BeginMain:
    BeginTry:
        CanThrow: await readDemo("guide_files_demo.txt")
    Catch: <io_exception> ex
        PrintLine: "Could not read the file"
    Catch: ...
        PrintLine: "Something else went wrong"
    EndTry
EndMain
EndProgram
```

```text
1: first line
2: second line
```

> **Portability: files.**
> - Perl opens a file into an existing handle, so it needs its own branch.
>   Perl also keeps the newline at the end of each line, so the example calls
>   `rtrim(line)`.
> - In Rust the loop clears `line` after each pass, because the Rust version
>   of `getline` appends to the string.
> - A file handle can be missing (the open can fail) in Swift, so the
>   generator declares handles as optional types. You do not need to unwrap
>   them yourself.

---

## 16. Handling Language Differences

### Conditional compilation

`BeginEval:` chooses which Codegen statements to translate. The test is
evaluated by the generator, not by the generated program, so only the chosen
branch reaches the output.

```codegen
BeginEval: language =~ m/py|swift/
    ... only for Python and Swift ...
ElseIfEval: language eq "cpp"
    ... only for C++ ...
ElseEval
    ... everything else ...
EndEval
```

| Test | Meaning |
|------|---------|
| `language eq "cpp"` | The target is exactly `cpp` |
| `language =~ m/py\|pl/` | The target matches the pattern |
| `language !~ m/py\|swift/` | The target does not match |
| `UseUtils` | The pragma is set |
| `!UseUtils` | The pragma is not set |
| `MaxItems == 3` | A numeric pragma has this value |
| `true`, `false` | Constants |

The target codes are `cpp`, `java`, `js`, `pl`, `py`, `rs` and `swift`. A
`BeginEval` statement starts at the left margin in the examples, but it also
works when indented.

### Passthrough code

`@@@...@@@` copies text into the output without translating it. Use it for
something the language has no Codegen function for, together with `BeginEval`
so that each target gets its own text.

```codegen
Pragma: UseUtils
Pragma: MaxItems = 3

BeginProgram: GuideEval

BeginMain:
    Comment: Which language was this program generated for?
BeginEval: language eq "cpp"
    PrintLine: "Generated for C++"
ElseIfEval: language eq "java"
    PrintLine: "Generated for Java"
ElseIfEval: language eq "js"
    PrintLine: "Generated for JavaScript"
ElseIfEval: language eq "pl"
    PrintLine: "Generated for Perl"
ElseIfEval: language eq "py"
    PrintLine: "Generated for Python"
ElseIfEval: language eq "rs"
    PrintLine: "Generated for Rust"
ElseEval
    PrintLine: "Generated for Swift"
EndEval

    Comment: A regular expression can group several languages
BeginEval: language =~ m/py|pl|js/
    PrintLine: "A dynamically typed language"
ElseEval
    PrintLine: "A statically typed language"
EndEval

    Comment: Pragmas can be tested too
BeginEval: UseUtils
    PrintLine: "UseUtils is on"
EndEval
BeginEval: MaxItems == 3
    PrintLine: "MaxItems is three"
EndEval

    Comment: Passthrough code is copied into the output unchanged
BeginEval: language eq "cpp"
    Statement: @@@ cout << "Passthrough from C++" << endl @@@
ElseIfEval: language eq "java"
    Statement: @@@ System.out.println("Passthrough from Java") @@@
ElseIfEval: language eq "js"
    Statement: @@@ console.log("Passthrough from JavaScript") @@@
ElseIfEval: language eq "pl"
    Statement: @@@ print "Passthrough from Perl\n" @@@
ElseIfEval: language eq "py"
    Statement: @@@ print("Passthrough from Python") @@@
ElseIfEval: language eq "rs"
    Statement: @@@ println!("Passthrough from Rust") @@@
ElseEval
    Statement: @@@ print("Passthrough from Swift") @@@
EndEval
EndMain
EndProgram
```

Generated for Python:

```text
Generated for Python
A dynamically typed language
UseUtils is on
MaxItems is three
Passthrough from Python
```

Generated for C++:

```text
Generated for C++
A statically typed language
UseUtils is on
MaxItems is three
Passthrough from C++
```

### Tips for portable programs

1. **Start with `Pragma: UseUtils`.** Swift needs it for `format`, regular
   expressions and `**`, and many other functions rely on it.
2. **Cast between number types** with `double()`, `long()` and `int()`.
3. **Print doubles with `format()`** so that every target shows the same text.
4. **Do not depend on map order**. Use `sortedKeys()`.
5. **Use `toOwned()`, `ref()` and `toSlice()` where the examples do.** They
   are needed for Rust and cost nothing elsewhere.
6. **Return new values** for numbers and strings. `inout` works for lists and
   maps in every target, but for numbers it needs C++, Perl, Rust or Swift.
7. **Test in every target you care about.**

### Differences that remain

Each of these is a difference between the target languages, not a defect in
a particular feature. Knowing them is enough to write portable programs.

| Area | Difference |
|------|------------|
| Number output | A `<double>` that holds a whole number prints as `10.0` in some targets and `10` in others. `{0:f}` and `{0:e}` without a precision also differ. Use `format` with a precision. |
| Exceptions | `exception_msg(ex)` includes the exception class name in some targets (see [chapter 14](#14-errors-assertions-and-contracts)). |
| Assertions | A failed assertion stops the program in every target, but the message differs. |
| Inheritance | Rust has no class inheritance. |
| `inout` numbers | Java, JavaScript and Python can't pass a number, string or boolean by reference. |
| Names | The generator restyles names, so two names can collide in one target (for example `MINIMUM_DEPOSIT` and `minimumDeposit()` in Swift). |
| Support software | Python needs `numpy` for `FRANGE`. JavaScript needs `sprintf-js`. |

---

## 17. Worked Example: A Statistics Report

This program ties the earlier chapters together. It reads numbers from the
command line, stores them in a class, and prints a formatted report. It uses
a pragma, a class with a list field, loops, a precondition, formatted output
and a usage message.

```codegen
Comment: Reads numbers from the command line and prints a small statistics report.
Pragma: UseCmdArgs
Pragma: UseUtils

BeginProgram: StatsReport

BeginClass: NumberStats
Private:
    ListDecl: [<double>] values

Public:
    BeginFunction: void __INIT()
        Assign: this.values = list()
    EndFunction

    BeginFunction: void add(<double> value)
        Statement: push(values, value)
    EndFunction

    BeginFunction: <int> numberCount()
        Return: int(listsize(values))
    EndFunction

    BeginFunction: <double> total()
        ScalarDecl: <double> sum = 0.0
        BeginFor: <uint> i in XRANGE(0, listsize(values))
            Assign: sum += values[i]
        EndFor
        Return: sum
    EndFunction

    BeginFunction: <double> mean()
        Precondition: numberCount() > 0 : "mean() needs at least one value"
        Return: total() / double(numberCount())
    EndFunction

    BeginFunction: <double> smallest()
        ScalarDecl: <double> result = values[0]
        BeginFor: <uint> i in XRANGE(0, listsize(values))
            BeginIf: values[i] < result
                Assign: result = values[i]
            EndIf
        EndFor
        Return: result
    EndFunction

    BeginFunction: <double> largest()
        ScalarDecl: <double> result = values[0]
        BeginFor: <uint> i in XRANGE(0, listsize(values))
            BeginIf: values[i] > result
                Assign: result = values[i]
            EndIf
        EndFor
        Return: result
    EndFunction
EndClass

BeginMain:
    BeginIf: program_args_equal(0)
        PrintLine: "Usage: StatsReport number [number ...]"
        Statement: exit(1)
    EndIf

    UserTypeDecl: ≤NumberStats≥ stats = new NumberStats()
    BeginFor: <uint> i in IRANGE(1, ARGC)
        Statement: stats.add(stod_w_default(program_arg(i), 0.0))
    EndFor

    PrintLine: format("{0:<10s}{1:>10s}", "Statistic", "Value")
    PrintLine: repeatString("-", 20)
    PrintLine: format("{0:<10s}{1:>10d}", "Count", stats.numberCount())
    PrintLine: format("{0:<10s}{1:>10.2f}", "Total", stats.total())
    PrintLine: format("{0:<10s}{1:>10.2f}", "Mean", stats.mean())
    PrintLine: format("{0:<10s}{1:>10.2f}", "Smallest", stats.smallest())
    PrintLine: format("{0:<10s}{1:>10.2f}", "Largest", stats.largest())
EndMain
EndProgram
```

Run it with `./compile_and_run.sh StatsReport py 4 8.5 15 16 23 42`:

```text
Statistic      Value
--------------------
Count              6
Total         108.50
Mean           18.08
Smallest        4.00
Largest        42.00
```

The output is identical in all seven targets. Here is how the program works:

1. `Pragma: UseCmdArgs` makes `ARGC` and `program_arg()` available.
   `Pragma: UseUtils` supplies `format` and the list functions.
2. `NumberStats` keeps the numbers in a private list. `add` appends to it.
   The other methods read it with index loops. The loops use `<uint>`
   because list indexes are unsigned, and they avoid `BeginForEach` because
   Rust visits list elements by reference.
3. `mean()` states a `Precondition`, which is checked when the program is
   built with `Pragma: DEBUG`.
4. `BeginMain:` first checks that the user supplied at least one number. If
   not, it prints a usage line and calls `exit(1)`.
5. A `BeginFor` loop converts each argument with `stod_w_default`. A
   non-numeric argument counts as `0.0`. For stricter handling, use `stod`
   inside a `BeginTry` block.
6. `format` lines up the report. `{0:<10s}` left-aligns the label and
   `{1:>10.2f}` right-aligns the number with two decimals.

Running it with no arguments:

```text
Usage: StatsReport number [number ...]
```

### Ideas for extending it

- Add a `median()` method. Sort a copy of the list first.
- Read the numbers from a file instead of the command line (see
  [chapter 15](#15-input-command-line-arguments-and-files)).
- Turn the report into a function that returns a string, and print it from
  `BeginMain:`.

---

## 18. Where to Go Next

- The [Codegen Language Reference](codegen.html) describes every statement,
  including forms this guide skips: `BeginBlock:`, `Debug:`, `Delete:`,
  `UserTypeDecl:` with `const`, `final` and `static` modifiers, byte
  buffers and binary files.
- The [Codegen Functions Reference](function_ref.html) lists the whole built-in
  library, including math, trigonometry, random numbers, character
  classification and atomics.
- Read the generated code in `test/`. It shows how each construct maps to
  each target.
- Copy a program from this guide, change it, and generate all seven targets.

### Keyword cheat sheet

| Purpose | Statement |
|---------|-----------|
| Program | `BeginProgram: Name` ... `BeginMain:` ... `EndMain` ... `EndProgram` |
| Pragma | `Pragma: UseUtils` |
| Comments | `Comment: text`, `BeginComment:` ... `EndComment`, `# discarded` |
| Variable | `ScalarDecl: <int> x = 1` |
| List | `ListDecl: [<int>] xs := 1, 2, 3` |
| Map | `MapDecl: {<string>\|<int>} m` |
| Tuple | `TupleDecl: «<int>\|<int>» t := 1, 2` |
| Object | `UserTypeDecl: ≤Account≥ a = new Account(args)` |
| Assignment | `Assign: x = x + 1`, `Assign: x += 1` |
| Output | `Print: a, b`, `PrintLine: a, b` |
| Call | `Statement: f(args)` |
| If | `BeginIf:` / `ElseIf:` / `Else:` / `EndIf` |
| Switch | `BeginSwitch:` / `Case:` / `Default:` / `EndSwitch` |
| Counting loop | `BeginFor: <int> i in XRANGE(0, n)` ... `EndFor` |
| Each loop | `BeginForEach: auto x in list` ... `EndForEach` |
| While | `BeginWhile: c` ... `EndWhile`, `BeginDoWhile:` ... `EndDoWhile: c` |
| Loop control | `Break:`, `Continue:` |
| Function | `BeginFunction: <int> f(<int> a)` ... `Return: v` ... `EndFunction` |
| Class | `BeginClass: Name` ... `EndClass`, constructor `__INIT` |
| Enum | `BeginEnum: Color := RED, GREEN` |
| Exceptions | `BeginTry:` / `CanThrow:` / `Catch:` / `EndTry`, `Throw:` |
| Contracts | `Assertion:`, `Precondition:`, `Postcondition:`, `Invariant:` |
| Per-language code | `BeginEval:` / `ElseIfEval:` / `ElseEval` / `EndEval` |
| Raw code | `Statement: @@@ code @@@` |
| Unpack a tuple | `UnpackTuple: t -> a, b` |

©2026 Richard Lesh.  All rights reserved.

[Codegen](https://pureprogrammer.org/Codegen/docs/) | [CodgenIDE](https://pureprogrammer.org/CodegenIDE/docs/) | [Pure Programmer](https://pureprogrammer.org)    | [Glowing Cat Software](https://glowingcat.com)
