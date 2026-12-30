# How to use this folder
1. Copy `context/` into the root of your Android Studio project.
2. Create `opencode.json` in the project root (merge if one exists):
```json
{
  "$schema": "https://opencode.ai/config.json",
  "instructions": ["context/AGENTS.md"]
}
```
3. Commit with Git, run `opencode` in the project root, pick a model with `/models`.
4. First prompt: "Read context/AGENTS.md, then do the first unchecked task in context/04-tasks.md. Stop when it is done."
5. One task per session works best with free models.
