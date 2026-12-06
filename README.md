![app_icon_256](app/src/main/resources/app_icon_256.png)

# CodegenIDE

A lightweight desktop IDE for the [Codegen](https://glowingcat.com) programming language. Codegen is a language-agnostic source language that generates equivalent programs in C++, Java, JavaScript, Perl, Python, Rust and Swift.

## Features

### Code Editor
- Syntax highlighting for Codegen source files (`.src`)
- Find and replace with regex support
- Undo/redo with deep history (200 levels)
- Block indent/outdent (Cmd/Ctrl+[ and ])
- Tab-to-spaces conversion on file open
- Monospaced font selection and sizing

### Code Generation
- Generate target language source from Codegen: C++, Java, JavaScript, Perl, Python, Swift
- Generate all languages at once
- Automatic regeneration when running if source has changed

### Generated Code Preview
- Side-by-side preview of the generated C++, Java, JavaScript, Perl, Python, Rust or Swift code with a language selector and line numbers
- Preview uses the same syntax colors as the editor, including the numbers, strings, directives, comments and punctuation settings
- Shows the generated file for the current source, `gen/<name>.<ext>` next to the `.src` file, after opening a file and after Save As

### Run & Test
- Compile and run generated code directly from the IDE
- Built-in terminal emulator with ANSI color support, scrollback, and text selection
- Command-line arguments field for passing args to programs
- Keyboard interrupt support (Ctrl+C)

### AI Assistant
- Integrated AI chat panel for coding assistance
- Multi-vendor LLM support: OpenAI, Anthropic, Google, DeepSeek, Alibaba, Ollama
- Context-aware: sends current source code and console output to the LLM
- Codegen language reference, built-in function reference and grammar included in the system prompt
- Retrieval-augmented answers (RAG): the Codegen Programmer Guide is split into sections at each `##` and `###` heading, and the most relevant sections are attached to each question (embeddings when the vendor supports them, keyword search otherwise)
- Status bar shows how many bytes are sent as System (system prompt plus reference documents), RAG (retrieved sections) and Document (editor, console and generated code)
- Rich rendering of replies with tables, math, Mermaid diagrams and syntax-highlighted code blocks in the Glowing Cat light and dark themes (a plain Swing renderer is used where JavaFX WebView is unavailable)
- Code suggestions with Accept/Reject workflow
- Styled message rendering (bold, italic, code blocks, headers)
- Configurable chat bubble colors and fonts
- **Agent tools** — the AI can search the web (Brave Search or Tavily, set up in **AI Settings > Web Search** with an API key and a **Get API key...** link; providers are defined in `ai_vendors.yml`), fetch web pages, list, read and write files, and run shell commands
- Writing a file or running a command asks first with green **Allow**, blue **Always** (that tool, for the rest of the session) and red **Deny** buttons; each tool call is shown in the chat as a card with its arguments and result
- A status pane at the bottom of the AI chat shows the working folder the tools are limited to, starting with the open file's folder; **Set Directory...** chooses another for the session. Paths outside it (including through `..` or symbolic links) and `~/.config/glowingcat`, `~/.ssh`, `~/.aws`, `~/.gnupg` and keychains are refused
- Tools work with OpenAI-compatible vendors (including Ollama models that support tools) and Anthropic. For OpenAI, requests that may use tools go through the Responses API (`/v1/responses`), since OpenAI's reasoning models only accept tools there; another OpenAI-compatible vendor that rejects tools on Chat Completions the same way is switched to it automatically. The Generic (YAML) vendor and models without tool support answer without them. A prompt stops after 25 tool rounds
- If the configured embedding model isn't on the server, RAG switches to the best embedding model the same server has (e.g. `nomic-embed-text` on Ollama) instead of falling back to keyword search
- The chat updates messages in place, so the view doesn't flash or jump to the top while the agent works

### Settings
- Customizable syntax highlighting colors (10 categories, including punctuation and operators)
- Console foreground/background colors
- AI chat font and size (any installed font)
- LLM vendor, model, and API key configuration with live model list fetching
- User prompt and AI response bubble colors
- Window size and layout persisted between sessions

### Multi-Platform Packaging
- GitHub Actions workflow for automated native packaging
- macOS: signed and notarized DMG (ARM64)
- Windows: MSI installer with code signing (x64, ARM64)
- Linux: DEB and RPM packages (x64, ARM64)
- File association for `.src` files with custom document icon
- Platform-specific JavaFX native libraries are bundled in each installer; Windows ARM64 has no OpenJFX build, so that installer omits JavaFX and the AI chat uses its Swing renderer
- Cross-platform Java zip (`codegenide-<version>-java.zip`) with launch scripts for Unix/macOS and Windows

### Help Menu
- CodegenIDE Help and the Codegen Language Reference
- Contact Support, Submit a Bug Report and Submit Feature Request
- Purchase License Key, License Key and Check for Updates (compares against the latest GitHub release)
- AI Settings and AI Assistant toggle

### Other
- Multiple windows (File → New)
- Native look and feel on each platform
- macOS integration (system menu bar, About/Preferences/Quit handlers)
- Donation splash screen and optional license key system

## AI Reference Documents

The AI chat's reference documents are packaged into the app from `app/src/main/resources/documentation/`:

| File | Used as | Copied from |
|------|---------|----------------------------------|
| `codegen.md` | System prompt | Codegen `docs/codegen.md` (Language Reference) |
| `function_ref.md` | System prompt | Codegen `docs/function_ref.md` (Functions Reference) |
| `Codegen.g4` | System prompt | Codegen `src/main/grammar/Codegen.g4` (grammar) |
| `programmer_guide.md` | RAG | Codegen `docs/programmer_guide.md` (Programmer Guide) |
| `projects/*.src` (180 example programs) | RAG | `pureprogrammer/projects/` |

- **System prompt** documents are listed in `documentation/doc-index.txt` and sent in full with every prompt.
- **RAG** documents are listed in `documentation/rag-index.txt`. Markdown files are split into sections at each `##` and `###` heading, and only the sections most relevant to the question are attached. Each example program in `projects/` is one chunk, labeled with its file name. The index is cached in `~/.config/glowingcat/codegenide/`.

These are copies, not links: when the Codegen documentation changes, copy the updated files into `app/src/main/resources/documentation/` and rebuild. To add a document, put it in that folder and list it in `doc-index.txt` or `rag-index.txt`.

## Requirements

- Java 21 or later
- Maven (for building)

## Building

```bash
mvn clean package
```

The project has two Maven modules: `aichat` (the reusable AI chat panel) and `app` (the IDE). The runnable jar is built in `app/target/`.

JavaFX is bundled by default using the native classifier for the build machine. For a build without bundled JavaFX (as used for Windows ARM64 and the Java zip), add `-P release`, and use `-Djavafx.platform=<classifier>` to override the classifier.

## Running

```bash
./run.sh
```

Or directly:

```bash
java -jar app/target/CodegenIDE-1.3.0.jar
```

The `lib/` directory contains runtime dependencies (Codegen compiler, Utils, ANTLR) that must be on the classpath. The default classpath can be overridden with `-Dcodegen.classpath=...`.

## License

GNU General Public License v3.0 — see [LICENSE](LICENSE) for details.

© 2026 Richard Lesh
