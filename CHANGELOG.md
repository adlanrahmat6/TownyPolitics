# TownyPolitics Changelog

## [1.14.0] — Feudal Vassals, Cabinet, Charters, Town Council Elections, Capital Relocation, Scandal Trials, Foreign Aid,Justice, Research, Occupation, Achievements, Congress Expansion
- **Feudal Vassal Chains** (`/feudalvassal`): multi-tier vassalage with cascading tribute
- **Cabinet & Ministries** (`/cabinet`): Finance, Defense, Foreign Affairs ministers
- **Town Charters** (`/charter`): custom town constitutions
- **Town Council Elections** (`/towncouncil`): independent mayoral elections
- **Capital Relocation** (`/relocatecapital`): move national capital with costs/bonuses
- **Scandal Trials** (`/scandaltrial`): corruption trials and reputation
- **Foreign Aid** (`/foreignaid`): send resources to allies

- **Justice/Court System** (`/justice`): file cases, sentence criminals, parole; integrates with exile/scandals
- **Research & Technology Tree** (`/research`): nation-funded research unlocking military/economic/civic bonuses
- **Occupation/Assimilation** (`/occupation`): loyalty decay in conquered nations, resistance uprisings, puppet governors
- **Achievements & Titles** (`/achievements`): milestone rewards and nation titles
- **Expanded World Congress** (`/congress`): sanctions, peacekeepers, international courts
## [1.12.0] — Economy Hooks, Map Bridge, Chronicle Pagination, DiscordSRV, SiegeWar Bridge, Notifications

### 💰 Economy Hooks (`economy-hooks:` config)
- **QuickShop & ChestShop integration** via reflection (no hard dependency)
- **Embargo Enforcement**: Automatically cancels shop transactions between embargoed nations
- **Tariff Application**: Applies configured tariff fees on cross-nation shop purchases
- Configurable: `hook-quickshop`, `hook-chestshop`, `embargo-block-multiplier`, `tariff-fee-percent`

### 🗺️ Map Bridge (`map-bridge:` config)
- **Unified support** for Dynmap, BlueMap, Squaremap, and Pl3xMap
- **Provinces**: Rendered as area markers at town spawns with province/nation labels
- **Trade Routes**: Drawn as lines between nation capitals with volume labels
- **Capitals**: Marked with special star icons
- Auto-updates every 5 minutes; `/townypolitics admin mapbridge rebuild` forces refresh
- Per-provider toggles: `dynmap`, `bluemap`, `squaremap`, `pl3xmap`

### 📖 Chronicle Book Pagination
- `/chronicle book <page>` to receive a specific page of the written book newspaper
- `/chronicle book` gives the full multi-page book
- Admin GUI includes "Rebuild Map Markers" button

### 🌐 DiscordSRV Bridge (`discordsrv:` config)
- Chronicle events sent to Discord as rich embeds
- Async, reflection-based, optional
- Configurable webhook URL, embed color, channel filtering

### 📱 PlaceholderAPI Expansion
- 20+ placeholders for propaganda, scandals, holidays, exile, zoning, discord bridge
- Examples: `%townypolitics_propaganda_campaigns%`, `%townypolitics_scandals_active%`, `%townypolitics_holiday_active%`

### ⚔️ SiegeWar Bridge
- Listens to SiegeWar events via reflection
- Applies stability modifiers on siege start/end
- Logs siege events to Chronicle

### 🔔 Notification Manager
- 5 delivery methods: CHAT, TITLE, SUBTITLE, ACTION_BAR, BOSS_BAR
- Per-type defaults (e.g., siege-started → CHAT + ACTION_BAR)
- Per-nation and per-player overrides
- 30+ convenience methods for all major game events

## [1.11.0] — Propaganda, Scandals, Exile & Defection, Holidays, Zoning Laws

### 📢 Propaganda (`/propaganda`)
- Launch propaganda campaigns against rival nations: **Boost Stability**, **Reduce Stability**, **Interfere Election**
- Each campaign costs treasury funds and lasts 3 days
- Rival nations can counter propaganda campaigns
- Commands: `/propaganda launch <target> <type>`, `/propaganda counter <id>`, `/propaganda list`, `/propaganda status <id>`

### 🕵️ Scandals (`/investigate`)
- Investigate rival nations for **Corruption**, **Election Fraud**, **Embezzlement**, **Abuse of Power**
- Uncovered scandals reduce target nation stability for 7 days
- Expose scandals publicly or suppress them at a cost
- Commands: `/investigate <target> <type>`, `/investigate expose <id>`, `/investigate suppress <id>`, `/investigate list`, `/investigate status <id>`

### 🚫 Exile & Defection (`/exile`, `/defect`)
- Nation leaders can exile players from their nation (default 30 days)
- Exiled players cannot rejoin their exiling nation
- Players can attempt to defect to another nation ($10,000 cost, 7-day cooldown)
- Commands: `/exile <player> <days>`, `/exile unexile <player>`, `/exile status <player>`, `/defect <nation>`

### 🎉 Holidays (`/holiday`)
- Declare national holidays: **Stability Boost** (+10), **Upkeep Reduction** (-25%), **Celebration**
- Costs treasury funds, lasts 1 day, max 3 holidays per term
- Commands: `/holiday declare <type>`, `/holiday end`, `/holiday status`, `/holiday list`

### 🏗️ Zoning Laws (`/zonelaws`)
- Town mayors set zoning laws per zone type: **Build Material**, **Plot Usage**, **Max Height**, **Min Lot Size**
- Applies to Residential, Commercial, Industrial, Agricultural, and Government zones
- Commands: `/zonelaws set <zone> <restriction> <value>`, `/zonelaws remove <zone>`, `/zonelaws list`, `/zonelaws get <zone> <restriction>`

### 🏛️ National Monuments (`/monument`)
- Build one national monument per nation from 8 types with unique passive bonuses
- **Statue of Liberty**: +10% immigration, +5 stability
- **War Memorial**: +15% military damage, -5% upkeep
- **Grand University**: +20% election quality, +10 stability
- **Central Bank**: +10% tax income, -5% deposit tax
- **Supreme Court**: +10% law effectiveness, -10% referendum cooldown
- **Olympic Stadium**: +15% mob drops, +5% crop growth
- **International Airport**: +25% trade volume, +10 stability
- **Space Port**: +50% wonder contribution speed, +20 stability
- Commands: `/monument build <type> <location>`, `/monument remove <type>`, `/monument list`, `/monument info <type>`

### 🌍 Ideology-Scaled Events (`/ideologyevent`)
- 6 event types with effects scaled by nation's ideology wing
- **Left Revolution**: Left-wing gains stability, Right-wing loses stability
- **Central Reforms**: Center-wing gains stability & election speed
- **Right Militarization**: Right-wing gains military bonuses
- **Global Depression**: All lose stability, worst for Left
- **Technological Boom**: All gain stability, best for Center
- **Cultural Renaissance**: All gain stability, best for Left
- Admin-only trigger: `/ideologyevent trigger <type>`

### 🔮 Expanded Espionage Missions
- **Assassination** (50% base): Eliminate key figure in target nation
- **Propaganda Plant** (70% base): Plant false propaganda in target
- **Sabotage Wonder** (60% base): Slow World Wonder construction
- All existing missions remain (Intel, Sabotage, Counter-Espionage)

### ⚙️ Per-Ideology Configuration
- New `ideology-config:` section with 9 ideologies
- Configurable: cost multipliers, election intervals, max laws, spy costs, success bonuses, base stability
- Example: Communism gets cheaper monuments, Fascism gets cheaper spy recruitment

---

## [1.10.0] — World Systems & Server-Wide Features

### 🌍 World Systems

**Server Seasons** (`/season`)
- Four seasons: Spring, Summer, Autumn, Winter
- Each season modifies crop growth, upkeep costs, and mob spawn rates
- Seasons auto-advance every 30 days
- Commands: `/season status`, `/season advance`, `/season set <season>`

**Global Events** (`/event`)
- Five events: Plague, Famine, Golden Age, Great Depression, Meteor Strike
- Server-wide effects on stability, crop growth, upkeep, and trade volume
- Meteor strike creates a crater at a random location
- Timed duration; commands: `/event start <event> [hours]`, `/event end`, `/event status`

**World Wonders** (`/wonder`)
- Four wonders: Great Library, Colossus, Internet, Space Elevator
- Nations contribute funds toward completion
- Builder nation earns a permanent server-wide bonus:
  - Great Library: +5 stability for all nations
  - Colossus: +10% military damage for all nations
  - Internet: +25% trade route volume for all nations
  - Space Elevator: 25% faster election cycles for all nations
- Commands: `/wonder list`, `/wonder status <id>`, `/wonder contribute <id> <amount>`

### 🤝 Diplomacy & Espionage

**Embassies** (`/embassy`)
- Build embassies between nations ($10,000 per embassy)
- One active embassy per nation pair
- Commands: `/embassy build <nation> <name>`, `/embassy close <id>`, `/embassy list`, `/embassy status <id>`

**Spies** (`/spy`)
- Recruit spies at three ranks: Initiate, Agent, Master
- Mission types: Intel, Sabotage, Counter-Espionage
- Spies have cooldowns and can be caught during missions
- Commands: `/spy recruit <name> <rank>`, `/spy mission <id> <nation> <type>`, `/spy retire <id>`, `/spy list`, `/spy status <id>`

### 💰 Economy & Markets

**Server Market** (`/market`)
- Server-wide auction house
- List items for sale; other players purchase them
- 5% market fee on all sales
- Max 10 active listings per player
- Commands: `/market list <item> <amount> <price>`, `/market buy <id>`, `/market cancel <id>`, `/market browse`, `/market my`

**Infrastructure** (`/infrastructure`)
- Build Railways, Roads, and Bridges
- Active infrastructure grants trade route volume bonuses
- Commands: `/infrastructure build <type> <id> <name>`, `/infrastructure demolish <type> <id>`, `/infrastructure list`, `/infrastructure status <type> <id>`

**Transport** (`/transport`)
- Build Teleport Pads and Fast Travel networks
- Teleport pads allow instant travel with a cooldown
- Commands: `/transport build <type> <id> <name>`, `/transport use <id>`, `/transport list`, `/transport status <type> <id>`

### 🐛 Bug Fixes
- Fixed `PlotManager` Towny API compatibility (`getWorldName()` → `getWorld()`)
- Fixed `NotRegisteredException` handling in plot town lookups
- Fixed premature class closure in `DataManager`
- Fixed lambda variable capture issues in new managers

---

## [1.9.0] — Townblocks & Plots

- Added `PlotManager` with townblock zoning (Residential, Commercial, Industrial, Agricultural, Government)
- Plot sales, rentals, and improvements (Paved Road, Street Lighting, Fencing, Drainage)
- Plot audit logs and decay tracking
- Commands: `/townblock zone`, `/townblock sell`, `/townblock buy`, `/townblock rent`, `/townblock info`, `/townblock improve`
- Town council roles and town budget categories

---

## [1.8.0] — SubIdeology & Diplomacy

- Added SubIdeology switching with cost and cooldown
- ProvinceManager: province governance, taxes, and projects
- ReferendumManager: nation referendums and recall votes
- MartialLawManager: martial law declaration and lifting
- TradeRouteManager: trade routes between nations with tariffs
- ConquestManager: conquest, occupation, and liberation

---

## [1.7.0] — Core Political Systems

- Nine ideologies across Left Wing, Central Wing, and Right Wing
- Leadership elections with candidates, manifestos, and runoff voting
- Political parties with memberships and manifestos
- Cabinet appointments and legislature management
- National stability system with automated civil wars
- National laws and martial law
- World Congress (UN) with server-wide resolution voting
- 3D sub-plots and apartments
- World Chronicle history archive and newspaper books
- Vassalage, embargoes, and custom town/nation rules
- PlaceholderAPI integration
