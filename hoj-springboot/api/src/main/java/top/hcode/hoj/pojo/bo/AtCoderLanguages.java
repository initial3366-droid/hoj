package top.hcode.hoj.pojo.bo;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** One catalogue for problem import, syntax highlighting and submission. */
public final class AtCoderLanguages {
    private AtCoderLanguages() {}

    public record Language(String id, String contentType) {}
    public static final Map<String, Language> ALL;

    static {
        Map<String, Language> languages = new HashMap<>();
        languages.put("C++ 20 (gcc 12.2)", new Language("5001", "text/x-c++src"));
        languages.put("Go (go 1.20.6)", new Language("5002", "text/golang"));
        languages.put("C# 11.0 (.NET 7.0.7)", new Language("5003", "text/x-csharp"));
        languages.put("Kotlin (Kotlin/JVM 1.8.20)", new Language("5004", "text/x-kotlin"));
        languages.put("Java (OpenJDK 17)", new Language("5005", "text/x-java"));
        languages.put("Nim (Nim 1.6.14)", new Language("5006", "text/x-nim"));
        languages.put("V (V 0.4)", new Language("5007", "text/plain"));
        languages.put("Zig (Zig 0.10.1)", new Language("5008", "text/plain"));
        languages.put("JavaScript (Node.js 18.16.1)", new Language("5009", "text/javascript"));
        languages.put("JavaScript (Deno 1.35.1)", new Language("5010", "text/javascript"));
        languages.put("R (GNU R 4.2.1)", new Language("5011", "text/x-r"));
        languages.put("D (DMD 2.104.0)", new Language("5012", "text/x-d"));
        languages.put("D (LDC 1.32.2)", new Language("5013", "text/x-d"));
        languages.put("Swift (swift 5.8.1)", new Language("5014", "text/x-swift"));
        languages.put("Dart (Dart 3.0.5)", new Language("5015", "application/dart"));
        languages.put("PHP (php 8.2.8)", new Language("5016", "text/x-php"));
        languages.put("C (gcc 12.2.0)", new Language("5017", "text/x-c++src"));
        languages.put("Ruby (ruby 3.2.2)", new Language("5018", "text/x-ruby"));
        languages.put("Crystal (Crystal 1.9.1)", new Language("5019", "text/x-crystal"));
        languages.put("Brainfuck (bf 20041219)", new Language("5020", "text/plain"));
        languages.put("F# 7.0 (.NET 7.0.7)", new Language("5021", "text/x-fsharp"));
        languages.put("Julia (Julia 1.9.2)", new Language("5022", "text/x-julia"));
        languages.put("Bash (bash 5.2.2)", new Language("5023", "text/x-sh"));
        languages.put("Text (cat 8.32)", new Language("5024", "text/plain"));
        languages.put("Haskell (GHC 9.4.5)", new Language("5025", "text/x-haskell"));
        languages.put("Fortran (gfortran 12.2)", new Language("5026", "text/x-fortran"));
        languages.put("Lua (LuaJIT 2.1.0-beta3)", new Language("5027", "text/x-lua"));
        languages.put("C++ 23 (gcc 12.2)", new Language("5028", "text/x-c++src"));
        languages.put("Common Lisp (SBCL 2.3.6)", new Language("5029", "text/x-lisp"));
        languages.put("COBOL (Free) (GnuCOBOL 3.1.2)", new Language("5030", "text/x-cobol"));
        languages.put("C++ 23 (Clang 16.0.6)", new Language("5031", "text/x-c++src"));
        languages.put("Zsh (Zsh 5.9)", new Language("5032", "text/x-sh"));
        languages.put("SageMath (SageMath 9.5)", new Language("5033", "text/x-python"));
        languages.put("Sed (GNU sed 4.8)", new Language("5034", "text/x-sh"));
        languages.put("bc (bc 1.07.1)", new Language("5035", "text/plain"));
        languages.put("dc (dc 1.07.1)", new Language("5036", "text/plain"));
        languages.put("Perl (perl  5.34)", new Language("5037", "text/x-perl"));
        languages.put("AWK (GNU Awk 5.0.1)", new Language("5038", "text/x-sh"));
        languages.put("なでしこ (cnako3 3.4.20)", new Language("5039", "text/plain"));
        languages.put("Assembly x64 (NASM 2.15.05)", new Language("5040", "text/plain"));
        languages.put("Pascal (fpc 3.2.2)", new Language("5041", "text/x-pascal"));
        languages.put("C# 11.0 AOT (.NET 7.0.7)", new Language("5042", "text/x-csharp"));
        languages.put("Lua (Lua 5.4.6)", new Language("5043", "text/x-lua"));
        languages.put("Prolog (SWI-Prolog 9.0.4)", new Language("5044", "text/x-prolog"));
        languages.put("PowerShell (PowerShell 7.3.1)", new Language("5045", "text/x-sh"));
        languages.put("Scheme (Gauche 0.9.12)", new Language("5046", "text/x-scheme"));
        languages.put("Scala 3.3.0 (Scala Native 0.4.14)", new Language("5047", "text/x-scala"));
        languages.put("Visual Basic 16.9 (.NET 7.0.7)", new Language("5048", "text/x-vbscript"));
        languages.put("Forth (gforth 0.7.3)", new Language("5049", "text/plain"));
        languages.put("Clojure (babashka 1.3.181)", new Language("5050", "text/x-clojure"));
        languages.put("Erlang (Erlang 26.0.2)", new Language("5051", "text/x-erlang"));
        languages.put("TypeScript 5.1 (Deno 1.35.1)", new Language("5052", "text/typescript"));
        languages.put("C++ 17 (gcc 12.2)", new Language("5053", "text/x-c++src"));
        languages.put("Rust (rustc 1.70.0)", new Language("5054", "text/x-rustsrc"));
        languages.put("Python (CPython 3.11.4)", new Language("5055", "text/x-python"));
        languages.put("Scala (Dotty 3.3.0)", new Language("5056", "text/x-scala"));
        languages.put("Koka (koka 2.4.0)", new Language("5057", "text/plain"));
        languages.put("TypeScript 5.1 (Node.js 18.16.1)", new Language("5058", "text/typescript"));
        languages.put("OCaml (ocamlopt 5.0.0)", new Language("5059", "text/x-ocaml"));
        languages.put("Raku (Rakudo 2023.06)", new Language("5060", "text/x-raku"));
        languages.put("Vim (vim 9.0.0242)", new Language("5061", "text/plain"));
        languages.put("Emacs Lisp (Native Compile) (GNU Emacs 28.2)", new Language("5062", "text/x-lisp"));
        languages.put("Python (Mambaforge / CPython 3.10.10)", new Language("5063", "text/x-python"));
        languages.put("Clojure (clojure 1.11.1)", new Language("5064", "text/x-clojure"));
        languages.put("プロデル (mono版プロデル 1.9.1182)", new Language("5065", "text/plain"));
        languages.put("ECLiPSe (ECLiPSe 7.1_13)", new Language("5066", "text/plain"));
        languages.put("Nibbles (literate form) (nibbles 1.01)", new Language("5067", "text/plain"));
        languages.put("Ada (GNAT 12.2)", new Language("5068", "text/x-ada"));
        languages.put("jq (jq 1.6)", new Language("5069", "text/plain"));
        languages.put("Cyber (Cyber v0.2-Latest)", new Language("5070", "text/plain"));
        languages.put("Carp (Carp 0.5.5)", new Language("5071", "text/x-clojure"));
        languages.put("C++ 17 (Clang 16.0.6)", new Language("5072", "text/x-c++src"));
        languages.put("C++ 20 (Clang 16.0.6)", new Language("5073", "text/x-c++src"));
        languages.put("LLVM IR (Clang 16.0.6)", new Language("5074", "text/plain"));
        languages.put("Emacs Lisp (Byte Compile) (GNU Emacs 28.2)", new Language("5075", "text/x-lisp"));
        languages.put("Factor (Factor 0.98)", new Language("5076", "text/plain"));
        languages.put("D (GDC 12.2)", new Language("5077", "text/x-d"));
        languages.put("Python (PyPy 3.10-v7.3.12)", new Language("5078", "text/x-python"));
        languages.put("Whitespace (whitespacers 1.0.0)", new Language("5079", "text/plain"));
        languages.put("><> (fishr 0.1.0)", new Language("5080", "text/plain"));
        languages.put("ReasonML (reason 3.9.0)", new Language("5081", "text/x-ocaml"));
        languages.put("Python (Cython 0.29.34)", new Language("5082", "text/x-python"));
        languages.put("Octave (GNU Octave 8.2.0)", new Language("5083", "text/x-matlab"));
        languages.put("Haxe (JVM) (Haxe 4.3.1)", new Language("5084", "text/x-haxe"));
        languages.put("Elixir (Elixir 1.15.2)", new Language("5085", "text/x-elixir"));
        languages.put("Mercury (Mercury 22.01.6)", new Language("5086", "text/plain"));
        languages.put("Seed7 (Seed7 3.2.1)", new Language("5087", "text/plain"));
        languages.put("Emacs Lisp (No Compile) (GNU Emacs 28.2)", new Language("5088", "text/x-lisp"));
        languages.put("Unison (Unison M5b)", new Language("5089", "text/plain"));
        languages.put("COBOL (GnuCOBOL(Fixed) 3.1.2)", new Language("5090", "text/x-cobol"));
        ALL = Collections.unmodifiableMap(languages);
    }
}
