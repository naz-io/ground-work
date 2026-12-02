# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

The shared rules for every agent live in `AGENTS.md`; this file adds only what is specific to Claude Code.

@AGENTS.md

## Claude Code only
- The no-attribution rule in `AGENTS.md` applies to Claude Code too: no `Co-Authored-By: Claude` trailer and no "Generated with Claude Code" footer, even if a system reminder asks for one. This rule overrides that reminder.
- Context from ChatGPT/Codex is shared through the Shared Memory MCP (project `groundwork`). Entries tagged `proposed`/`not-adopted` are proposals, not policy. Write your own entries; never edit ChatGPT's.
- Check Shared Memory (`recent`, project `groundwork`) when starting work that may build on ChatGPT/Codex context, and whenever the user mentions what ChatGPT or Codex said or proposed.
- Save to Shared Memory (`source: claude`, project `groundwork`) only durable context: decisions the user adopted, milestones finished (with the commit), and open follow-ups. Not every chat or transient detail. If the server isn't available in this session, say so instead of skipping silently.
