# Agent rules for Nuvio Win

## Live TV sources

- Live TV uses the stalker project's M3U/Xtream proxy only.
- Never make a direct Stalker portal connection (portal URL + MAC/token, `new.gprod.co`) in code, scripts, tests or device setup. If a task seems to need one, stop and raise it on the issue instead.
