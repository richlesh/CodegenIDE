<link rel="stylesheet" href="styles.css">

# Codegen Language Reference

Codegen is a generic programming language designed to be transpiled into multiple target languages including C++, Java, JavaScript, Perl, Python, Rust, and Swift. Programs are written in `.src` files using a keyword-prefixed syntax that maps to common programming constructs across all supported targets.

New to Codegen? The [Codegen Programmer Guide](programmer_guide.html) is a step-by-step tutorial with worked examples.

---

## Table of Contents

- [Program Structure](#program-structure)
- [Pragmas](#pragmas)
- [Comments](#comments)
- [Data Types](#data-types)
- [Variable Declarations](#variable-declarations)
- [Operators](#operators)
- [Output](#output)
- [Flow Control](#flow-control)
- [Loops](#loops)
- [Functions](#functions)
- [Classes](#classes)
- [Enumerations](#enumerations)
- [Exception Handling](#exception-handling)
- [Conditional Compilation](#conditional-compilation)
- [Built-in Functions](#built-in-functions)
- [Subscript Access](#subscript-access)
- [Object Instantiation](#object-instantiation)
- [Static Members](#static-members)
- [Assertions and Contracts](#assertions-and-contracts)
- [Blocks](#blocks)
- [Debug Statement](#debug-statement)
- [Delete Statement](#delete-statement)
- [Complete Examples](#complete-examples)
- [Code Generation](#code-generation)

---

## Program Structure

Every Codegen program has a standard structure:

```
BeginProgram: ProgramName

BeginMain:
    ... statements ...
EndMain
EndProgram
```

Global declarations (variables, functions, classes, enums) can appear between `BeginProgram:` and `BeginMain:`.

### Example: HelloWorld.src

```
BeginProgram: HelloWorld

BeginMain:
    PrintLine: "Hello, World!"
EndMain
EndProgram
```

---

## Pragmas

Pragmas configure compiler behavior and are placed at the top of the file, before `BeginProgram:`.

```
Pragma: Name
Pragma: Name = Value
```

### Common Pragmas

| Pragma | Description |
|--------|-------------|
| `UseUnicode` | Enable Unicode/codepoint support |
| `UseCmdArgs` | Enable command-line argument handling |
| `UseUtils` | Include utility functions |

### Example

```
Pragma: UseUnicode
Pragma: UseCmdArgs
Pragma: UseUtils

BeginProgram: MyProgram
...
```

---

## Comments

### Single-line Comment

Single line comments are passed through to the transpiled code.

```
Comment: This is a single-line comment
```

### Block Comment

Block comments are passed through to the transpiled code.

```
BeginComment:
This is a multi-line comment.
It can span several lines.
EndComment
```

### Codegen Comments

Lines beginning with `#` (at column 0) are treated as Codegen source comments and are skipped.  They do not get put in the transpiled code.  These comments can also be placed at the end of code lines.

```
# This is a single-line comment that gets discarded
expr # inline comment
```

---

## Data Types

### Scalar Types

Scalar types are denoted with angle brackets:

| Syntax | Description |
|--------|-------------|
| `<byte>` | Byte (8-bit signed) |
| `<short>` | Short integer (16-bit signed) |
| `<int>` | Integer (32-bit signed) |
| `<long>` | Long integer (64-bit signed) |
| `<float>` | Single-precision (32-bit) Floating point |
| `<double>` | Double-precision (64-bit) floating point |
| `<string>` | String (UTF-8) |
| `<char>` | Character (language specific) |
| `<char*>` | Immutable string reference |
| `<bool>` | Boolean |
| `<codepoint_t>` | Unicode codepoint (32-bit) |
| `<ifilehandle>` | Input file handle |
| `<ofilehandle>` | Output file handle |
| `<io_exception>` | I/O exception type |

### Optional Types

Append `?` to make any type optional (nullable):

```
<int>?        // optional int
<string>?     // optional string
≤Complex≥?    // optional user type
```

Use `!` to force-unwrap an optional value:

```
variable!
```

### List Types

Lists use square bracket notation:

```
[<int>]          // list of int
[<string>]       // list of string
[[<int>]?]       // list of optional lists of int (nested)
```

### Map Types

Maps use curly brace notation with key and value types separated by `|`:

```
{<string>|<string>}    // map from string to string
{<int>|<double>}       // map from int to double
```

### Tuple Types

Tuples use angle-quote notation (`«»`) with types separated by `|`:

```
«<string>|<int>»             // tuple of string and int
«<int>|<double>|<string>»    // tuple of int, double, and string
```

### User-Defined Types

User types and Enumerations use the `≤≥` delimiters:

```
≤Complex≥       // user type Complex
≤CompassPoint≥  // user type CompassPoint
≤Color≥         // Enum type Color
```

---

## Variable Declarations

### Scalar Variables

```
ScalarDecl: <type> name = value
ScalarDecl: const <type> name = value
ScalarDecl: final <type> name = value
ScalarDecl: static <type> name = value
```

Multiple variables can be declared in one statement:

```
ScalarDecl: <int> x = 0, y = 1, z = 2
```

### Modifiers

| Modifier | Description |
|----------|-------------|
| `const` / `final` | Immutable variable |
| `static` | Static (class-level or global) |
| `auto` | Auto-inferred type (used in loops) |

### List Variables

Lists can be declared in various ways.  The first form creates an empty expandable list.  The second form creates a list initialized with values.  The third form is used to assign one list to another.  The final form declares a fixed size list.

```
ListDecl: [<type>] name                        // empty list
ListDecl: [<type>] name := val1, val2, val3    // initialized list
ListDecl: [<type>] name = expr                 // assign from expression
ListDecl: [<type>] name[size]                  // sized list
```

### Map Variables

Maps can be declared in various ways.  The first form declares an empty map.  The second creates a map that is pre-initialized with values.  The final form is for assigning one map to another.

```
MapDecl: {<keyType>|<valueType>} name               // empty map
MapDecl: {<keyType>|<valueType>} name := k1=>v1, k2=>v2   // initialized map
MapDecl: {<keyType>|<valueType>} name = expr         // assign from expression
```

### Tuple Variables

Tuples are immutable so they must be intialized with values or with another tuple.

```
TupleDecl: «<type1>|<type2>» name := val1, val2
TupleDecl: «<type1>|<type2>|<type3>» name = expr
```

### User Type Variables

User defined variable types must be initialized with a value/args that would be passed to the constructor.  The `new` form creates a dynamically allocated object.

```
UserTypeDecl: ≤TypeName≥ name = new TypeName(args)
UserTypeDecl: const ≤TypeName≥ name = value
```

### Tuple Unpacking

```
UnpackTuple: tupleExpr -> var1, var2, var3
```

---

## Operators

### Assignment

```
Assign: variable = expr
Assign: variable += expr
Assign: variable -= expr
Assign: variable *= expr
Assign: variable /= expr
Assign: variable %= expr
Assign: variable <<= expr
Assign: variable >>= expr
Assign: variable &= expr
Assign: variable |= expr
Assign: variable ^= expr
Assign: variable &&&= expr    // string concatenation assignment
```

### Arithmetic Operators

| Operator | Description |
|----------|-------------|
| `+` | Addition |
| `-` | Subtraction |
| `*` | Multiplication |
| `/` | Floating Point Division |
| `//` | Integer division |
| `%` | Modulus |
| `**` | Exponentiation |

### Comparison Operators (Numeric)

| Operator | Description |
|----------|-------------|
| `==` | Equal to |
| `!=` | Not equal to |
| `<` | Less than |
| `>` | Greater than |
| `<=` | Less than or equal |
| `>=` | Greater than or equal |

### Comparison Operators (String)

| Operator | Description |
|----------|-------------|
| `eq` | String equal |
| `ne` | String not equal |
| `lt` | String less than |
| `gt` | String greater than |
| `le` | String less than or equal |
| `ge` | String greater than or equal |

### Regular Expression Operators

| Operator | Description |
|----------|-------------|
| `=~` | Matches regex |
| `!~` | Does not match regex |

### Logical Operators

| Operator | Description |
|----------|-------------|
| `&&` | Logical AND |
| `\|\|` | Logical OR |
| `!` | Logical NOT |

### Bitwise Operators

| Operator | Description |
|----------|-------------|
| `&` | Bitwise AND |
| `\|` | Bitwise OR |
| `^` | Bitwise XOR |
| `~` | Bitwise NOT |
| `<<` | Arithmetic/Logical Left shift |
| `>>` | Arithmetic right shift |
| `>>>` | Logical right shift |

### String Concatenation

The `&&&` operator concatenates strings:

```
ScalarDecl: <string> full = first &&& " " &&& last
```

### Ternary Operator

```
condition ? trueExpr : falseExpr
```

---

## Output

### Print (no newline)

```
Print: expr
Print: expr1, expr2, expr3
```

### PrintLine (with newline)

```
PrintLine: expr
PrintLine: expr1, expr2, expr3
PrintLine:                        // prints just a newline
```

### Formatted Output

Use the `format()` function with positional format specifiers:

```
PrintLine: format("{0:d} + {1:d} = {2:d}", a, b, a + b)
PrintLine: format("{0:s} is {1:.2f}", name, value)
```

Format specifiers follow the pattern `{index:format}`:
- `d` — integer
- `f` — floating point
- `.Nf` — floating point with N decimal places
- `s` — string
- `c` — character
- `x` — hexadecimal

---

## Flow Control

### If / ElseIf / Else

```
BeginIf: condition
    ... statements ...
ElseIf: condition
    ... statements ...
Else:
    ... statements ...
EndIf
```

### Switch / Case

```
BeginSwitch: expr
    Case: value1
        ... statements ...
    Case: value2, value3
        ... statements ...
    Default:
        ... statements ...
EndSwitch
```

### Break and Continue

```
Break:
Continue:
```

---

## Loops

### For Loop with Range

```
BeginFor: auto i in XRANGE(start, end)
    ... statements ...
EndFor

BeginFor: <int> i in IRANGE(start, end)
    ... statements ...
EndFor

BeginFor: <int> i in IRANGE(start, end, step)
    ... statements ...
EndFor
```

**Range functions:**
- `XRANGE(start, end)` — exclusive of end (like Python's `range`)
- `XRANGE(start, end, step)` — exclusive of end with step
- `IRANGE(start, end)` — inclusive of end
- `IRANGE(start, end, step)` — inclusive with step
- `FRANGE(start, end, step)` — floating-point range

### C-style For Loop

```
BeginFor: initExpr; condExpr; incrExpr
    ... statements ...
EndFor
```

### For-Each Loop

```
BeginForEach: auto item in collection
    ... statements ...
EndForEach
```

### While Loop

```
BeginWhile: condition
    ... statements ...
EndWhile
```

### Do-While Loop

```
BeginDoWhile:
    ... statements ...
EndDoWhile: condition
```

---

## Functions

### Function Definition

```
BeginFunction: returnType functionName(argType1 arg1, argType2 arg2)
    ... statements ...
    Return: value
EndFunction
```

### Void Functions

```
BeginFunction: void doSomething(<int> x)
    PrintLine: x
EndFunction
```

### Static Functions

```
BeginFunction: static void helper(<int> n)
    ... statements ...
EndFunction
```

### Async Functions

Needed for async JavaScript functions.  Has no meaning in other languages.
```
BeginFunction: async void readFile(<string> path) throws <io_exception>
    ... statements ...
EndFunction
```

### Function Calls

```
Statement: functionName(arg1, arg2)
Expression: functionName(arg1, arg2)
```

### Functions Returning Collections

```
BeginFunction: [<string>] reverseList([<string>] x)
    ListDecl: [<string>] y
    ...
    Return: y
EndFunction
```

### Inout Parameters

Use `inout` for pass-by-reference parameters:

```
BeginFunction: void swap(inout <int> a, inout <int> b)
    ...
EndFunction
```

### Variadic Arguments

```
BeginFunction: void printAll(<string> first, ...)
    ...
EndFunction
```

---

## Classes

### Class Definition

```
BeginClass: ClassName extends SomeOtherClass
Private:
    ScalarDecl: <type> field1
    ScalarDecl: <type> field2

Public:
    BeginFunction: void __INIT(<type> param1, <type> param2)
        Assign: field1 = param1
        Assign: field2 = param2
    EndFunction

    BeginFunction: <type> methodName()
        Return: field1
    EndFunction
EndClass
```

### Key Features

- **Constructor:** Named `__INIT`
- **Access modifiers:** `Public:`, `Private:`, `Protected:`
- **Inheritance:** `BeginClass: Child extends Parent`
- **Interfaces:** `BeginClass: MyClass implements Interface1, Interface2`
- **`this` keyword:** Reference the current object

### Object Creation and Method Calls

```
UserTypeDecl: ≤ClassName≥ obj = new ClassName(arg1, arg2)
Statement: obj.methodName()
ScalarDecl: <type> result = obj.methodName()
PrintLine: obj.toString()
```

### Method Chaining

```
PrintLine: a.add(b).toString()
```

---

## Enumerations

### Enum Definition

```
BeginEnum: EnumName := VALUE1, VALUE2, VALUE3
```

### Enum with Explicit Values

```
BeginEnum: Color := RED = 1, GREEN = 2, YELLOW = 3, BLUE = 4
```

### Enum Usage

```
UserTypeDecl: ≤EnumName≥ var = EnumName::VALUE1
```

### Static Enum Access

```
CompassPoint::NORTH
Color::RED
```

### Enum Utility Functions

| Function | Description |
|----------|-------------|
| `enumToString(e)` | Convert enum value to string |
| `enumToInt(e)` | Convert enum value to integer |
| `intToEnum("EnumName", n)` | Convert integer to enum value |

---

## Exception Handling

### Try / Catch

```
BeginTry:
    CanThrow: riskyOperation()
Catch: <exception_type> variableName
    ... handle error ...
Catch: ...
    ... catch-all handler ...
EndTry
```

### Throwing Exceptions

```
Throw: <io_exception> : "Error message"
```

### Finally / Defer

Finally is not supported by all target languages so often used in a conditional language eval.
```
BeginTry:
    BeginFinally:
        ... cleanup code ...
    EndFinally
    CanThrow: riskyOperation()
Catch: <io_exception> ex
    PrintLine: exception_msg(ex)
EndTry
```

### Functions That Throw

```
BeginFunction: void readFile(<string> path) throws <io_exception>
    ...
EndFunction
```

### CanThrow Statement

Use `CanThrow:` to mark expressions that may throw exceptions:

```
CanThrow: await readTextFile(filespec)
CanThrow: result = dangerousFunction()
```

---

## Conditional Compilation

The `BeginEval` / `EndEval` construct allows language-specific code paths. This is essential because target languages sometimes require different approaches for the same operation.

```
BeginEval: language =~ m/py|swift/
    ... Python/Swift specific code ...
ElseIfEval: language =~ m/cpp|java/
    ... C++/Java specific code ...
ElseEval:
    ... default code for other languages ...
EndEval
```

### Eval Expressions

| Expression | Description |
|------------|-------------|
| `language =~ m/pattern/` | Language matches regex |
| `language !~ m/pattern/` | Language doesn't match regex |
| `pragma_name` | Pragma is defined/true |
| `!pragma_name` | Pragma is not defined/false |
| `pragma == value` | Pragma equals integer value |
| `pragma eq "value"` | Pragma equals string value |
| `true` / `false` | Boolean literals |

### Language Codes

| Code | Language |
|------|----------|
| `cpp` | C++ |
| `java` | Java |
| `js` | JavaScript |
| `pl` | Perl |
| `py` | Python |
| `rs` | Rust |
| `swift` | Swift |

---

## Built-in Functions

### Type Casting

| Function | Description |
|----------|-------------|
| `char(expr)` | Convert to char |
| `byte(expr)` | Convert to byte |
| `short(expr)` | Convert to short |
| `int(expr)` | Convert to int |
| `long(expr)` | Convert to long |
| `int16(expr)` | Convert to 16-bit int |
| `int32(expr)` | Convert to 32-bit int |
| `int64(expr)` | Convert to 64-bit int |
| `double(expr)` | Convert to double |
| `string(expr)` | Convert to string |


### Null Check

| Function | Description |
|----------|-------------|
| `isNull(expr)` | Check if value is null or optional value has no value |

### Collection Functions

| Function | Description |
|----------|-------------|
| `listsize(list)` | Get list size |
| `mapsize(map)` | Get map size |
| `mapkeys(map)` | Get map keys |
| `mapkeysAsList(map)` | Get map keys as a list |
| `push(list, value)` | Append to list |
| `isEmptyMap(map)` | Check if map is empty |
| `mapContains(map, key)` | Check if map contains key |
| `mapRemove(map, key)` | Remove key from map |
| `listToString(list)` | Convert list to string |
| `mapToString(map)` | Convert map to string |
| `tupleToString(tuple)` | Convert tuple to string |
| `tuple(v1, v2, ...)` | Create a tuple |

### String Functions

| Function | Description |
|----------|-------------|
| `strlen(str)` | Get string length (language specific) |
| `find(str, substr)` | Find substring position |
| `char_at(str, index)` | Get character at index |
| `codepoint_at(str, index)` | Get codepoint at index |
| `tolower(c)` | Convert to lowercase |
| `toupper(c)` | Convert to uppercase |
| `format(fmt, ...)` | Formatted string |

### Conversion Functions

| Function | Description |
|----------|-------------|
| `stoi_w_default(str, default)` | String to int with default |
| `stol_w_default(str, default)` | String to long with default |
| `stod_w_default(str, default)` | String to double with default |

### Math Functions

| Function | Description |
|----------|-------------|
| `sqrt(x)` | Square root |
| `pow(x, y)` | Power |
| `exp(x)` | Exponential |
| `log(x)` | Natural logarithm |
| `sin(x)` | Sine |
| `cos(x)` | Cosine |
| `atan(x)` | Arctangent |
| `abs(x)` | Absolute value |
| `max(a, b)` | Maximum |
| `min(a, b)` | Minimum |
| `sgn(x)` | Sign function |
| `pi()` | Pi constant |

### I/O Functions

| Function | Description |
|----------|-------------|
| `openFileRead(path)` | Open file for reading |
| `close(handle)` | Close file handle |
| `getcodepoint(var, handle)` | Read a codepoint |
| `putcodepoint(cp)` | Write a codepoint |
| `binmode(handle)` | Set binary file I/O mode |
| `utf8mode(handle)` | Set UTF-8 text file I/O mode |
| `isBad(handle)` | Check if file handle is invalid |

### Program Functions

| Function | Description |
|----------|-------------|
| `program_arg(n)` | Get command-line argument n |
| `program_args_equal(n)` | Check if arg count equals n |
| `program_args_not_equal(n)` | Check if arg count doesn't equal n |
| `program_args_less_than(n)` | Check if arg count < n |
| `program_args_equal_or_more(n)` | Check if arg count ≥ n |
| `exit(code)` | Exit program with code |


### Constants

| Constant | Description |
|----------|-------------|
| `PROGRAM_NAME` | Program name |
| `ARGC` | Argument count |
| `EOF` | End of file marker |
| `STRING_NOT_FOUND` | String search not-found sentinel |

See [Codegen Functions Reference](function_ref.html) for additional available functions. The [Codegen Programmer Guide](programmer_guide.html) shows how to use them in complete programs.
---

## Passthrough

Passthrough allows embedding target-language-specific code directly:

```
Statement: @@@target_language_code@@@
```

This is typically used within `BeginEval` blocks for language-specific operations.

---

## Subscript Access

### List Subscript

```
list[index]
```

### Map Lookup

```
map{key}
```

### Tuple Subscript

Tuples use 1-based indexing with angle quotes:

```
tuple«1»    // first element
tuple«2»    // second element
```

---

## Object Instantiation

```
new ClassName(arg1, arg2)
new List [<type>](args)
new Map {<keyType>|<valueType>}(entries)
```

---

## Static Members

Static members and methods are accessed with the `::` operator:

```
ClassName::MEMBER
ClassName::methodName(args)
```

---

## Assertions and Contracts

| Statement | Description |
|-----------|-------------|
| `Assertion: expr` | Runtime assertion |
| `Assertion: expr : "message"` | Assertion with message |
| `Precondition: expr : "message"` | Function precondition |
| `Postcondition: expr : "message"` | Function postcondition |
| `Invariant: expr : "message"` | Loop/class invariant |

### Example

```
BeginFunction: ≤Complex≥ recip()
    ScalarDecl: final <double> magSquared = real * real + imaginary * imaginary
    Precondition: magSquared != 0. : "Can't compute reciprocal of 0+0i"
    Return: new Complex(real / magSquared, -imaginary / magSquared)
EndFunction
```

---

## Blocks

Group statements in a block:

```
BeginBlock:
    ... statements ...
EndBlock
```

---

## Debug Statement

```
Debug: expr
Debug: condition : expr1, expr2
```

---

## Delete Statement

```
Delete: object
```

---

## Complete Examples

* Sequence: 
[HelloWorld.src](../../examples/HelloWorld.src) |
[HelloWorlds.src](../../examples/HelloWorlds.src) |
[Sequence1.src](../../examples/Sequence1.src) |
[Sequence2.src](../../examples/Sequence2.src)

* Selection:
[Selection1.src](../../examples/Selection1.src) |
[Selection2.src](../../examples/Selection2.src) |
[Selection3.src](../../examples/Selection3.src) |
[Selection4.src](../../examples/Selection4.src) |
[Selection5.src](../../examples/Selection5.src)

* Iteration:
[Iteration1.src](../../examples/Iteration1.src) |
[Iteration2.src](../../examples/Iteration2.src) |
[Iteration3.src](../../examples/Iteration3.src) |
[Iteration4.src](../../examples/Iteration4.src) |
[Iteration5.src](../../examples/Iteration5.src) |
[Iteration6.src](../../examples/Iteration6.src)

* Assertions: 
[Assertions1.src](../../examples/Assertions1.src) |
[Assertions2.src](../../examples/Assertions2.src) |
[Assertions3.src](../../examples/Assertions3.src)

* Command Line Arguments: 
[CmdLineArgs1.src](../../examples/CmdLineArgs1.src) |
[CmdLineArgs2.src](../../examples/CmdLineArgs2.src) |
[CmdLineArgs3.src](../../examples/CmdLineArgs3.src)

* Console Input: 
[ConsoleInput1.src](../../examples/ConsoleInput1.src) |
[ConsoleInput2.src](../../examples/ConsoleInput2.src)

* Enumerations: 
[Enums1.src](../../examples/Enums1.src) |
[Enums2.src](../../examples/Enums2.src)

* Exceptions: 
[Exceptions1.src](../../examples/Exceptions1.src) |
[Exceptions2.src](../../examples/Exceptions2.src) |
[Exceptions3.src](../../examples/Exceptions3.src) |
[Exceptions4.src](../../examples/Exceptions4.src) |
[Exceptions5.src](../../examples/Exceptions5.src)

* File I/O: 
[FileIO1.src](../../examples/FileIO1.src) |
[FileIO2.src](../../examples/FileIO2.src) |
[FileIO3.src](../../examples/FileIO3.src) |
[FileIO4.src](../../examples/FileIO4.src) |
[FileIO5.src](../../examples/FileIO5.src) |
[FileIO6.src](../../examples/FileIO6.src) |
[FileIO7.src](../../examples/FileIO7.src) |
[FileIO8.src](../../examples/FileIO8.src) |
[FileIO9.src](../../examples/FileIO9.src) |
[FileIO10.src](../../examples/FileIO10.src)

* Functions: 
[Functions1.src](../../examples/Functions1.src) |
[Functions2.src](../../examples/Functions2.src) |
[Functions3.src](../../examples/Functions3.src) |
[Functions4.src](../../examples/Functions4.src) |
[Functions5.src](../../examples/Functions5.src)

* Lists: 
[Lists1.src](../../examples/Lists1.src) |
[Lists2.src](../../examples/Lists2.src) |
[Lists3.src](../../examples/Lists3.src) |
[Lists4.src](../../examples/Lists4.src) |
[Lists5.src](../../examples/Lists5.src) |
[Lists6.src](../../examples/Lists6.src)

* Maps/Dictionaries: 
[Maps1.src](../../examples/Maps1.src) |
[Maps2.src](../../examples/Maps2.src) |
[Maps3.src](../../examples/Maps3.src)

* Math: 
[Math1.src](../../examples/Math1.src) |
[Math2.src](../../examples/Math2.src)

* Operators: 
[Operators1.src](../../examples/Operators1.src) |
[Operators2.src](../../examples/Operators2.src) |
[Operators3.src](../../examples/Operators3.src) |
[Operators4.src](../../examples/Operators4.src) |
[Operators5.src](../../examples/Operators5.src) |
[Operators6.src](../../examples/Operators6.src) |
[Operators7.src](../../examples/Operators7.src) |
[Operators8.src](../../examples/Operators8.src)

* Output Formatting: 
[OutputFormatting1.src](../../examples/OutputFormatting1.src) |
[OutputFormatting2.src](../../examples/OutputFormatting2.src) |
[OutputFormatting3.src](../../examples/OutputFormatting3.src) |
[OutputFormatting4.src](../../examples/OutputFormatting4.src)

* Regular Expressions: 
[RegEx1.src](../../examples/RegEx1.src) |
[RegEx2.src](../../examples/RegEx2.src) |
[RegEx3.src](../../examples/RegEx3.src)

* Stream I/O: 
[StreamIO1.src](../../examples/StreamIO1.src) |
[StreamIO2.src](../../examples/StreamIO2.src) |
[StreamIO3.src](../../examples/StreamIO3.src)

* Strings: 
[Strings1.src](../../examples/Strings1.src) |
[Strings2.src](../../examples/Strings2.src) |
[Strings3.src](../../examples/Strings3.src) |
[Strings4.src](../../examples/Strings4.src)

* Tuples: 
[Tuples1.src](../../examples/Tuples1.src) |
[Tuples2.src](../../examples/Tuples2.src) |
[Tuples3.src](../../examples/Tuples3.src) |
[Tuples4.src](../../examples/Tuples4.src)

---

## Code Generation

To generate target language source from a `.src` file:

```bash
./codegen.sh ProgramName cpp|java|js|pl|py|rs|swift
```

To compile and run the generated code:

```bash
./compile_and_run.sh ProgramName cpp|java|js|pl|py|rs|swift
```

©2026 Richard Lesh.  All rights reserved.

[Codegen](https://pureprogrammer.org/Codegen/docs/) | [CodgenIDE](https://pureprogrammer.org/CodegenIDE/docs/) | [Pure Programmer](https://pureprogrammer.org)    | [Glowing Cat Software](https://glowingcat.com)