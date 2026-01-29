# Nusha Language Toolchain

Lexer, parser, and interpreter for the Nusha language, developed as part of CSI311 (Compilers / Language Implementation).

This repository contains a complete language toolchain for Nusha, including lexical analysis, parsing, and execution through an interpreter. The project focuses on understanding how high-level language constructs are processed and executed through successive stages of a language pipeline.

---

## Academic Use Notice
This repository contains coursework completed for CSI311.
It is shared for portfolio and educational review purposes only.

If you are currently enrolled in CSI311 or a similar course, do not
copy or submit this code as your own work. Doing so would violate
academic integrity policies.

---

## Overview

The Nusha language toolchain processes source programs through the following stages:

1. **Lexer** – Converts raw source text into tokens
2. **Parser** – Builds structured representations of programs from tokens
3. **Interpreter** – Executes programs by evaluating parsed structures and applying language semantics

The goal of the project was not performance optimization, but correctness, clarity, and a solid understanding of language implementation concepts.

---

## What This Demonstrates

- Designing and implementing a multi-stage language pipeline
- Working with custom grammars and language rules
- Translating source code into executable behavior
- Managing program state and evaluation logic
- Debugging language behavior across lexer, parser, and interpreter boundaries
- Working within and extending an existing codebase (provided scaffolding)

---

## Tech Stack

- **Language:** Java  
- **Paradigm:** Interpreter-based language execution  
- **Context:** Academic compiler / language implementation coursework  

---

## Project Structure

> Folder names may vary slightly depending on course distribution.

- `lexer/` – Token definitions and lexical analysis logic  
- `parser/` – Grammar rules and parsing logic  
- `interpreter/` – Program evaluation and execution logic  
- `samples/` (if present) – Example Nusha programs used for testing  

---

## How to Run

This project was developed as a course artifact and is not packaged as a standalone application.

Typical usage during development involved:
1. Opening the project in an IDE (e.g., IntelliJ / Eclipse)
2. Running the main entry point class provided by the course framework
3. Supplying a Nusha source file as input
4. Verifying interpreter output against expected behavior

---

## Attribution

This project was developed as part of **CSI311**.  
Some supporting files and project scaffolding (such as base classes, interfaces, or test harness code) were provided by the instructor.

All language-specific logic, interpreter behavior, and core implementation work were written by me within the scope of the course assignments.

---

## Notes

- **Originally built:** Fall 2025  
- This repository reflects my understanding of compiler and interpreter concepts at the time.
- If revisiting this project today, I would focus on improving error handling, modularity between stages, and test coverage.

