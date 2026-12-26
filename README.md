> **Source-Available Portfolio (All Rights Reserved)** — Source code is publicly visible solely for technical portfolio review and authorship verification (milkydev.xyz / Inflexus.world). Copying, compiling for deployment, running on third-party servers, redistribution, and AI/LLM-assisted adaptation are prohibited. [Full terms](https://inflexus.world/abuse).

<p align="center"><img src="assets/icon.png" width="128" height="128" alt="HTTP Chat Bridge icon"></p>

<h1 align="center">HTTP Chat Bridge</h1>

<p align="center">Bukkit plugin with a small localhost HTTP endpoint: a Discord or Telegram bot on the same machine posts a message, and it appears in the game chat.</p>

<p align="center">
  <a href="https://github.com/milkycloud-dev/http-chat-bridge/actions/workflows/build.yml"><img src="https://github.com/milkycloud-dev/http-chat-bridge/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-proprietary-lightgrey" alt="License: proprietary"></a>
</p>

<p align="center"><a href="#english">English</a> | <a href="#русский">Русский</a></p>

<a id="english"></a>

## English

### Overview

Bridging a Discord channel or a Telegram chat into Minecraft usually means a large plugin with a bot token inside the game server. This plugin keeps the game side minimal. It opens an HTTP endpoint on `127.0.0.1` only, checks a shared token and broadcasts the text. The bot, its token and all Discord or Telegram logic live in a separate process that you control.

The direction is one way: from outside into the game.

### API

`POST /broadcast` with a JSON body:

```json
{
  "token": "the value from config.yml",
  "source": "discord",
  "display": "Alice",
  "message": "hello from Discord"
}
```

In game this becomes `[Discord: Alice]: hello from Discord`. `source` may be `discord`, `telegram` or anything else, which is shown as `Remote`.

| Response | Meaning |
|---|---|
| `200 {"status":"ok"}` | broadcast queued on the main thread |
| `400 {"status":"bad"}` | no `message` field |
| `400 {"status":"rejected"}` | message empty after cleaning, or it looks like a command |
| `403 {"status":"forbidden"}` | wrong or missing token |
| `405 {"status":"method"}` | not a POST |

`/health` answers `{"status":"ok"}` for monitoring.

```bash
curl -s -X POST http://127.0.0.1:18765/broadcast \
  -H 'Content-Type: application/json' \
  -d '{"token":"<token>","source":"telegram","display":"Bob","message":"hi"}'
```

### Message cleaning

- Control characters and the `§` colour sign are removed from names and messages.
- Names lose square brackets and are cut to 32 characters. An empty name becomes `User`.
- Messages are joined into one line and cut to 200 characters.
- Messages that start with `/`, `?` or `!`, or contain `run_command` or `suggest_command`, are rejected. Remote users cannot make the server or other players run commands.

### Requirements

- Java 21
- Bukkit, Spigot or Paper API 1.21
- A sender process on the same host (a Discord or Telegram bot, a webhook relay, a cron script)

### Configuration

| Key | Default | Meaning |
|---|---|---|
| `port` | `18765` | local port of the endpoint |
| `token` | `CHANGE_ME` | shared secret; an empty value disables the plugin |

### Known limitations

- The endpoint listens on `127.0.0.1` only. A sender on another machine needs an SSH tunnel or a local relay.
- There is no rate limit. The sender is trusted to throttle.
- The JSON reader is minimal and understands flat string fields only.
- The token is compared with a plain string comparison, which is acceptable on a loopback interface and not meant for exposure to a network.
- Game chat is not sent back to Discord or Telegram.

### License

View only. See [LICENSE](LICENSE) and [upstream notices](NOTICE-PATCHES.md).


<a id="русский"></a>

## Русский

### Обзор

Мост между каналом Discord или чатом Telegram и Minecraft обычно означает большой плагин с токеном бота прямо на игровом сервере. Этот плагин держит игровую часть минимальной. Он открывает HTTP-адрес только на `127.0.0.1`, проверяет общий токен и выводит текст в чат. Бот, его токен и вся логика Discord или Telegram живут в отдельном процессе, которым вы управляете сами.

Направление одно: снаружи в игру.

### API

`POST /broadcast` с телом JSON:

```json
{
  "token": "значение из config.yml",
  "source": "discord",
  "display": "Alice",
  "message": "привет из Discord"
}
```

В игре это превращается в `[Discord: Alice]: привет из Discord`. `source` бывает `discord`, `telegram` или любым другим, тогда в чате будет `Remote`.

| Ответ | Значение |
|---|---|
| `200 {"status":"ok"}` | сообщение поставлено в очередь на главном потоке |
| `400 {"status":"bad"}` | нет поля `message` |
| `400 {"status":"rejected"}` | после очистки сообщение пустое или похоже на команду |
| `403 {"status":"forbidden"}` | неверный или пустой токен |
| `405 {"status":"method"}` | запрос не POST |

`/health` отвечает `{"status":"ok"}` для мониторинга.

```bash
curl -s -X POST http://127.0.0.1:18765/broadcast \
  -H 'Content-Type: application/json' \
  -d '{"token":"<токен>","source":"telegram","display":"Bob","message":"привет"}'
```

### Очистка сообщений

- Из имён и сообщений убираются управляющие символы и знак цвета `§`.
- Из имён убираются квадратные скобки, длина режется до 32 символов. Пустое имя превращается в `User`.
- Сообщение собирается в одну строку и режется до 200 символов.
- Сообщения, которые начинаются с `/`, `?` или `!` либо содержат `run_command` или `suggest_command`, отклоняются. Удалённый пользователь не сможет заставить сервер или игроков выполнить команду.

### Требования

- Java 21
- API Bukkit, Spigot или Paper 1.21
- Процесс-отправитель на той же машине (бот Discord или Telegram, ретранслятор вебхуков, скрипт по расписанию)

### Настройки

| Ключ | По умолчанию | Назначение |
|---|---|---|
| `port` | `18765` | локальный порт |
| `token` | `CHANGE_ME` | общий секрет; пустое значение выключает плагин |

### Известные ограничения

- Адрес слушается только на `127.0.0.1`. Отправителю на другой машине нужен SSH-туннель или локальный ретранслятор.
- Ограничения частоты нет, притормаживать должен отправитель.
- Разбор JSON минимальный и понимает только плоские строковые поля.
- Токен сравнивается обычным сравнением строк. Для петлевого интерфейса этого достаточно, выставлять адрес в сеть не предполагается.
- Чат игры обратно в Discord или Telegram не отправляется.

### Лицензия

Только для ознакомления. См. [условия](LICENSE) и [права авторов исходных компонентов](NOTICE-PATCHES.md).
