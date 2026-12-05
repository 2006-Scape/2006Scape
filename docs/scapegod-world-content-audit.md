# Scapegod world and content audit

The server owns movement, combat outcomes, skill XP, quest state, shops, loot, and saved characters. The Android client uses the repository cache and the existing game protocol to present those systems.

| Area | Evidence in the existing server | This update |
| --- | --- | --- |
| Towns, regions and dungeons | The cache map index describes terrain. The spawn file has 2,426 records across 205 map regions. Object actions and teleport definitions govern access. | The Android atlas exposes named landmarks and every indexed cache region. Route, gate and instance access still depends on the corresponding server handlers. |
| Quests | Quest stages and rewards are implemented in Java handlers and Kotlin quest plugins. The quest table explicitly flags disabled entries. | Existing quests retain their state and rewards. Disabled quests still need their own server progression, scripts and testing. |
| Combat and loot | NPC definitions and the 4,001 per-ID drop tables support existing encounters. Separate handlers implement encounters such as Barrows and the Fight Caves. | Drop lookups use a validated ID index without changing the configured probabilities. New boss encounters and a full encounter-by-encounter playthrough remain outside this change. |
| Skills | Server skill handlers award XP. The legacy level curve reaches level 99. | Each Android skill cell opens exact server XP, base and current levels, and XP to the next level. Training coverage still depends on the activities implemented by the server. |
| Shops and transport | Shops load from the shop configuration file. NPC and object handlers and teleport requirements govern stock, purchases and access. | The atlas adds destinations to browse. Travel and purchasing continue through the existing server handlers. |
| Random events and minigames | Event plugins include the Genie, Sandwich Lady, Frog, Freaky Forester and Zanaris Choir. Existing minigame handlers include Pest Control, Castle Wars and Fishing Trawler. | These remain on their current server paths. Activity-specific Android interfaces and completion checks are still needed. |
| Treasure and rares | NPC drops already include three clue tiers. Each scroll previously rolled its reward on first click. | Field trails add three saved dig stages per tier on existing terrain. The final dig consumes the scroll and rolls the original tier’s rewards. Android displays the reward container. |
| Multiplayer and accounts | Nearby actors are sent in bit-packed updates. Accounts use character saves. | Updates cap tracked lists at their protocol limit and retire stale IDs. Login checks are throttled for each account and IP address pair. Successful legacy authentication upgrades the password to salted PBKDF2 on the next save, and character saves replace the previous file only after writing the new one. |

The atlas and server codes are covered by automated tests. Full route access, boss and minigame playthroughs, and crowded live sessions still need in-game verification.
