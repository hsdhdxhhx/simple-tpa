# SimpleTPA

SimpleTPA is a lightweight teleport request plugin for Paper 1.21+ servers. Players can send, accept, deny, or toggle incoming teleport requests with configurable expiration, warmup, and cooldown timers.

## Features

- `/tpa` and `/tpahere` requests with `/tpaccept` and `/tpdeny` support.
- Per-player toggle (`/tpatoggle`) to block incoming teleport requests.
- Configurable request expiration, teleport warmup (cancels on block movement or damage), and request cooldown.
- Bypass permissions for warmup and cooldown timers.
- Tab completion for online player names and pending requesters.

## Commands & Permissions

| Command | Description | Permission | Default |
| --- | --- | --- | --- |
| `/tpa <player>` | Request to teleport to another player | `simpletpa.tpa` | `true` |
| `/tpahere <player>` | Request another player to teleport to you | `simpletpa.tpahere` | `true` |
| `/tpaccept [player]` | Accept the latest or a specific pending request | `simpletpa.accept` | `true` |
| `/tpdeny [player]` | Deny the latest or a specific pending request | `simpletpa.deny` | `true` |
| `/tpatoggle` | Toggle accepting incoming teleport requests | `simpletpa.toggle` | `true` |
| `/simpletpa reload` | Reload `config.yml` | `simpletpa.admin` | `op` |

Additional permissions:

| Permission | Description | Default |
| --- | --- | --- |
| `simpletpa.bypass.warmup` | Skip teleport warmup delay | `op` |
| `simpletpa.bypass.cooldown` | Skip teleport cooldown | `op` |

## Default Configuration

```yaml
request-timeout-seconds: 60
warmup-seconds: 3
cooldown-seconds: 15
```

All plugin messages are also configurable in `config.yml` using MiniMessage formatting.

## Requirements

- Paper / Purpur 1.21+
- Java 21+

## Support
If this plugin is useful to your server, you can donate via Bitcoin:
`bc1qs80pt6h38dfefuq058tmclzxmm9fmlzqqzmyqy`
