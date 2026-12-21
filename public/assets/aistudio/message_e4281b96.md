Prompt Setup Fcc :

```md
Set up Free Claude Code (FCC) on this Windows machine with zero API keys, then wire it into OpenCode so Claude models show up in the model picker.

Do these steps in order and verify each one:

1. INSTALL FREECLAUDECODE
Run the official installer non-interactively (PowerShell):
& ([scriptblock]::Create((irm "https://raw.githubusercontent.com/Alishahryar1/free-claude-code/main/scripts/install.ps1")))
Then add "%USERPROFILE%\.local\bin" to the current session PATH and confirm `fcc-server --version` works.

2. START THE SERVER
Start fcc-server in the background (Start-Process -WindowStyle Hidden).
Wait until http://127.0.0.1:8082/health returns 200.

3. ADD A KEYLESS CUSTOM PROVIDER (Kilo Free)
POST http://127.0.0.1:8082/admin/api/config/apply with JSON body:
{"values":{},"custom_provider":{"action":"create","values":{"display_name":"Kilo Free","base_url":"https://api.kilo.ai/api/gateway/v1","api_format":"openai_chat","model_ids":["kilo-auto/free"]}}}
Parse custom_provider_id from the response. Do NOT add any api key — leave api_keys empty. This gateway answers without auth.

4. SET THE DEFAULT MODEL
POST http://127.0.0.1:8082/admin/api/config/apply with:
{"values":{"MODEL":"<custom_provider_id>/kilo-auto/free"}}

5. VERIFY PROXY
POST http://127.0.0.1:8082/v1/messages with headers Content-Type: application/json, anthropic-version: 2023-06-01 and body:
{"model":"<custom_provider_id>/kilo-auto/free","max_tokens":64,"messages":[{"role":"user","content":"say ok"}]}
Expect HTTP 200 with text "ok".

6. WRITE OPENCODE GLOBAL CONFIG
Create or merge C:\Users\<user>\.config\opencode\opencode.json with this content (replace <custom_provider_id> with the real id from step 3):
{
  "$schema": "https://opencode.ai/config.json",
  "providers": {
    "free-claude-code": {
      "name": "Free Claude Code",
      "package": "@opencode/ai/providers/openai/responses",
      "settings": {
        "baseURL": "http://127.0.0.1:8082/v1",
        "apiKey": "fcc-local",
        "headerTimeout": false,
        "chunkTimeout": false,
        "timeout": false
      },
      "models": {
        "<custom_provider_id>/kilo-auto/free": {
          "name": "Kilo Free (Nemotron)",
          "capabilities": {"tools": true, "input": ["text"], "output": ["text"]},
          "limit": {"context": 200000, "output": 64000}
        },
        "claude-fable-5-2": {
          "name": "Claude Fable 5.2",
          "capabilities": {"tools": true, "input": ["text", "image"], "output": ["text"]},
          "limit": {"context": 200000, "output": 64000}
        },
        "claude-opus-5-5": {
          "name": "Claude Opus 5.5",
          "capabilities": {"tools": true, "input": ["text", "image"], "output": ["text"]},
          "limit": {"context": 200000, "output": 64000}
        },
        "claude-sonnet-5-5": {
          "name": "Claude Sonnet 5.5",
          "capabilities": {"tools": true, "input": ["text", "image"], "output": ["text"]},
          "limit": {"context": 200000, "output": 64000}
        },
        "claude-haiku-5-5": {
          "name": "Claude Haiku 5.5",
          "capabilities": {"tools": true, "input": ["text", "image"], "output": ["text"]},
          "limit": {"context": 200000, "output": 64000}
        }
      }
    }
  }
}

7. RELOAD AND VERIFY
Run: opencode reload
Run: opencode models
Confirm output includes free-claude-code/claude-opus-5-5, claude-sonnet-5-5, claude-haiku-5-5, claude-fable-5-2 and the kilo free model.

8. TEST A REAL REPLY
Run: opencode run -m "free-claude-code/claude-opus-5-5" "reply with exactly: ok"
Expect "ok".

9. NOTE
- No API key is needed anywhere.
- The Claude model names are labels routed by FCC to the free Kilo gateway.
- If the desktop model picker does not show the new provider, fully quit and reopen OpenCode, then open Select model and look for "Free Claude Code".
- If fcc-server dies after reboot, restart it with fcc-server or the Free Claude Code desktop shortcut.

10. GET MORE MODELS 
- Add More Models Into OpenCode Like : ChatGPT, Gemini, Kimi, Grok, Deepseek And More...
- Don't Add Any Trash Models
- Use Fcc Github Link To Add More Models
```