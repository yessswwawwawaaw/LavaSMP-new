# LavaSMP (Paper 1.21.x, Java 21)

DonutSMP-style SMP plugin for Paper/Java + Bedrock (Geyser/Floodgate) servers with zero required external plugin dependencies.

## Build `LavaSMP-1.0.0.jar`

### Option A: Local Maven (Java 21 + Maven)
```bash
mvn clean package
```
Output: `target/LavaSMP-1.0.0.jar`

### Option B: GitHub Actions (No Local Tools Needed)
1. Upload this folder to a new GitHub repository.
2. Go to the **Actions** tab and run **Build LavaSMP**.
3. Download the compiled `LavaSMP-1.0.0.jar` artifact.

## Install on Gaming4Free
1. Upload `LavaSMP-1.0.0.jar` into your server's `plugins/` folder.
2. Restart the server.
3. Edit `plugins/LavaSMP/config.yml` as needed (`server-region`, `keyall-interval-seconds`, `rtp-cooldown-seconds`, `rtp-warmup-seconds`, `starting-balance`, `rtp-radius`, `shop`, `shardshop`).
4. Data persists automatically in `plugins/LavaSMP/` (`players.yml`, `warps.yml`, `teams.yml`, `auctions.yml`, `orders.yml`).

## Commands
- **Economy**: `/bal`, `/baltop`, `/pay <player> <amount>`, `/shop`, `/sell [hand|all]`, `/shardshop`
- **Trading**: `/ah`, `/ahsell <price>`, `/orders [create <material> <amount> <priceEach>]`
- **Teleport**: `/rtp`, `/sethome [name]`, `/home [name]`, `/delhome [name]`, `/tpa <player>`, `/tpahere <player>`, `/tpaccept`, `/tpadeny`, `/spawn`, `/warp [name]`, `/afk`
- **Social & Utility**: `/team <create|invite|join|leave|chat|info>`, `/scoreboard`, `/nv`, `/phantom`, `/settings`, `/stats [player]`, `/pearl [save|pull|clear|status]`
- **Admin (`lavasmp.admin` / OP)**: `/lavagive <player> <money|shards|key> <amount>`, `/setspawn`, `/setwarp <name>`
