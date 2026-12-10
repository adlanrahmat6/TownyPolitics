# TownyPolitics

TownyPolitics 1.14.0 adds nation-level political systems and server-wide world systems to Towny servers.
---

##  Overview

**TownyPolitics** transforms Towny nations and towns into living political ecosystems. From 3-wing political ideologies and democratic elections to multi-chunk 3D apartments, provincial governors, binding diplomatic treaties, and automated SiegeWar civil wars, this addon gives server communities deep peacetime and wartime governance.

-----------------------------------Main Features---------------------------------------------

* ** 3-Wing Ideology System (`/ideology`)**
  * Choose from **9 distinct ideologies** across **Left Wing** (*Communism, Socialism, Anarchism*), **Central Wing** (*Democracy, Liberalism, Republic*), and **Right Wing** (*Ultranationalism, Fascism, Conservatism*).
  * Every ideology offers balanced mechanical pros and cons—affecting deposit taxes, daily upkeep, crop growth, SiegeWar/PvP combat damage, alliance rules, and scheduled elections.
* ** Citizen Stability & Automated Civil Wars (`/stability`)**
  * Citizens vote **Approve (Loyalist)** or **Disapprove (Dissident)** in an interactive GUI.
  * Dropping below **50%** or **25%** stability triggers escalating deposit tax penalties (`20%` and `50%`).
  * Falling below **10% stability** triggers a **Civil War** at Towny's `NewDayEvent`—seceding all dissident-owned plots into a new Rebel Nation and automatically launching a **SiegeWar** siege on the capital!
* ** Leadership elections with candidates, manifestos, candidate registration, and runoff elections **
* ** Political parties with memberships, leaders, and manifestos **
* ** Cabinet appointments for foreign affairs, treasury, defense, interior, and executive government**
* ** Provinces & Dual-Tax Governance (`/province`)**
  * Group towns under an appointed **Governor** with `/town`-style status screens (`/province <name>`).
  * **Ideology-Driven Consent:** Left & Right-Wing leaders create provinces and adjust taxes by decree, while **Central-Wing** nations require democratic consent from Mayors and Governors.
  * Supports Governor provincial taxes (up to **50%**) and locked **Nation Override Taxes**.
* ** Binding Diplomatic Treaties (`/treaty`)**
  * Sign timed agreements between nations: **Non-Aggression Pacts (`NAP`)**, **Open-Border Agreements (`OPEN_BORDERS`)**, and **Mutual Defense Treaties (`MDT`)**.
* ** National Laws & Martial Law (`/laws`)**
  * Enact up to **1 law during peacetime** and **2 laws during wartime** via an interactive GUI—including **Martial Law** (suspends elections for Central-Wing nations while under siege), **Desperate Measures**, **War Economy**, **Forced Conscription**, **Agricultural Subsidies**, and **State Censorship**.
* ** Town Council & Budget (`/politics town`)**
  * Mayors appoint town council roles: **Sheriff**, **Treasurer**, **Clerk**, **Builder**.
  * Allocate town treasury across **Infrastructure**, **Defense**, **Public Works**, and **Emergency** budget categories.
* ** War System (`/war`)**
  * Declare war on rival nations, track **war score**, and end wars. Broadcasts war declarations and conclusions server-wide.
* ** Townblock Management (`/townblock`)**
  * Zone townblocks (Residential, Commercial, Industrial, Agricultural, Government).
  * Sell, buy, rent, and improve townblocks with audit logging.
  * Improvements: Paved Road, Street Lighting, Fencing, Drainage.
* ** Multi-Chunk 3D Sub-Plots & Apartments (`/subplot`)**
  * Define custom **3D bounding boxes of unlimited size** across single or multiple chunks for apartments, hotel rooms, or penthouses.
  * Plot owners control sale vs. 24-hour rent modes, custom pricing, and mandatory rules buyers must accept before claiming.
* ** The World Chronicle (`/chronicle`)**
  * Automatically logs major server history (towns founded/fallen, wars declared, civil wars, elections) into an in-game archive GUI and printable **Written Book** newspapers.
* ** Vassalage, Embargoes & Custom Rules (`/vassal`, `/embargo`, `/townrules`, `/nationrules`)**
  * Subjugate rival nations for daily tribute, enforce trade sanctions on chest shops and teleports, and display clickable town/nation rulebooks directly in `/town` and `/nation`.
* ** Server Seasons (`/season`)**
  * Spring, Summer, Autumn, Winter cycle automatically every 30 days, each modifying crop growth, upkeep costs, and mob spawn rates server-wide.
* ** Global Events (`/event`)**
  * Plague, Famine, Golden Age, Great Depression, and Meteor Strike strike the server with timed duration and server-wide effects on stability, production, and trade.
* ** World Wonders (`/wonder`)**
  * Great Library, Colossus, Internet, and Space Elevator. Nations contribute funds toward completion; the builder nation earns a permanent server-wide bonus.
* ** Embassies (`/embassy`)**
  * Build embassies between nations to formalize diplomatic relations ($10,000 per embassy, one active per nation pair).
* ** Spies (`/spy`)**
  * Recruit Initiate, Agent, and Master spies. Send them on Intel, Sabotage, Counter-Espionage, **Assassination**, **Propaganda Plant**, or **Sabotage Wonder** missions against rival nations.
* ** Server Market (`/market`)**
  * Server-wide auction house where players list items for sale and others purchase them. 5% market fee on all sales.
* ** Infrastructure (`/infrastructure`)**
  * Build Railways, Roads, and Bridges for trade route volume bonuses.
* ** Transport (`/transport`)**
  * Build Teleport Pads and Fast Travel for rapid inter-city travel.
* ** Propaganda (`/propaganda`)**
  * Launch propaganda campaigns against rival nations: **Boost Stability** (+10 stability), **Reduce Stability** (-10 stability), or **Interfere Election** (disrupt elections).
  * Each campaign costs treasury funds and lasts 3 days. Rival nations can counter propaganda with spy operations.
* ** Scandals (`/investigate`)**
  * Investigate rival nations for **Corruption**, **Election Fraud**, **Embezzlement**, or **Abuse of Power**.
  * Uncovered scandals reduce target nation stability for 7 days. Expose scandals publicly or suppress them at a cost.
* ** Exile & Defection (`/exile`, `/defect`)**
  * Nation leaders can exile players from their nation for a set duration (default 30 days).
  * Exiled players cannot rejoin. Players can attempt to defect to another nation (cost $10,000, 7-day cooldown).
* ** Holidays (`/holiday`)**
  * Declare national holidays: **Stability Boost** (+10 stability), **Upkeep Reduction** (-25% upkeep), or **Celebration**.
  * Costs treasury funds, lasts 1 day, max 3 per term.
* ** Zoning Laws (`/zonelaws`)**
  * Town mayors set zoning laws per zone type: **Build Material**, **Plot Usage**, **Max Height**, **Min Lot Size**.
  * Applies to Residential, Commercial, Industrial, Agricultural, and Government zones.

* ** Economy Hooks (`economy-hooks` config)**
  * Integrates with **QuickShop** and **ChestShop** via reflection (no hard dependency).
  * **Embargo Enforcement**: Automatically cancels shop transactions between embargoed nations.
  * **Tariff Application**: Applies configured tariff fees on cross-nation shop purchases.
  * Fully configurable via `economy-hooks:` section.

* ** Map Bridge (`map-bridge` config)**
  * Unified support for **Dynmap**, **BlueMap**, **Squaremap**, and **Pl3xMap**.
  * Renders **Provinces** as area markers with town spawns.
  * Draws **Trade Routes** as lines between nation capitals with volume labels.
  * Marks **Nation Capitals** with special star icons.
  * Auto-updates every 5 minutes; `/townypolitics admin mapbridge rebuild` forces refresh.
  * Fully configurable per provider via `map-bridge:` section.

* ** Chronicle Book Pagination**
  * `/chronicle book <page>` to receive a specific page of the written book newspaper.
  * `/chronicle book` gives the full multi-page book.
  * Admin GUI "Rebuild Map Markers" button now also available for MapBridge.

* ** DiscordSRV Bridge & PlaceholderAPI Expansion** (v1.12.0)
  * Chronicle events sent to Discord as rich embeds.
  * 20+ PlaceholderAPI placeholders for propaganda, scandals, holidays, exile, zoning, and more.

* ** SiegeWar Bridge & Notification Manager** (v1.12.0)
  * Listens to SiegeWar events via reflection; applies stability modifiers.
  * 5 delivery methods (Chat, Title, Subtitle, Action Bar, Boss Bar) with per-type/nation/player overrides.

--------------------------------Commands & Aliases------------------------------------------

| Command | Aliases | Description |
| :--- | :--- | :--- |
| `/ideology` | `/nideology` | Open the 3-Wing Nation Ideology GUI |
| `/stability` | `/approval`, `/loyalty` | View Nation Stability and vote Approve/Disapprove |
| `/laws` | `/nationlaws`, `/decree` | Enact or repeal National Laws & Martial Law |
| `/province` | `/prov` | Create, view (`/province <name>`), and tax provinces |
| `/treaty` | `/diplomacy`, `/pact` | Propose and accept timed diplomatic treaties |
| `/subplot` | `/sp`, `/apartment` | Create, price, rule, and rent/buy 3D sub-plots |
| `/chronicle` | `/newspaper`, `/history` | View server history or print a newspaper book (`/chronicle book [page]`) |
| `/nationvote` | `/nvote` | Cast your ballot in an active leadership election |
| `/electionterm` | `/setelectiondays` | One-time permanent election interval setup |
| `/vassal` | `/puppet` | Subjugate nations, pay tribute, or revolt |
| `/embargo` | `/sanction` | Place or lift trade sanctions on rival nations |
| `/townrules` | `/trules` | View or edit Town Rules |
| `/nationrules` | `/nrules` | View or edit Nation Rules |
| `/townblock` | `/tb`, `/plot` | Zone, sell, buy, rent, improve your townblock |
| `/war` | `/declarewar`, `/endwar` | Declare, end, or view war status |
| `/season` | `/seasons` | View or manage server seasons (Admin) |
| `/event` | `/globalevent` | View or manage global events (Admin) |
| `/wonder` | `/wonders` | View, contribute to, or manage world wonders |
| `/embassy` | `/embassies` | Build and manage embassies between nations |
| `/spy` | `/espionage` | Recruit and manage spies for espionage missions |
| `/market` | `/tradepost` | Buy and sell items on the server-wide market |
| `/infrastructure` | `/infra` | Build railways, roads, and bridges for trade bonuses |
| `/transport` | `/teleport`, `/travel` | Build and use teleport pads and fast travel |
| `/propaganda` | `/prop` | Launch and manage propaganda campaigns |
| `/investigate` | `/scandal` | Investigate rival nations for scandals |
| `/zonelaws` | `/zoning` | Set town zoning laws and plot-use restrictions |
| `/exile` | `/defect` | Exile players or defect to another nation |
| `/holiday` | `/fest` | Declare national holidays |
| `/justice` | `/court`, `/trial` | File cases, sentence, and parole criminals |
| `/research` | `/tech`, `/science` | Research national technologies |
| `/occupation` | — | Manage occupied nations and puppet governors |
| `/achievements` | `/titles`, `/milestones` | View nation achievements and titles |
| `/feudalvassal` | `/feudal`, `/vassalchain` | Manage feudal vassal chains |
| `/cabinet` | `/ministry`, `/ministries` | Manage national cabinet and ministries |
| `/charter` | `/constitution` | Create and manage town charters |
| `/towncouncil` | `/townelection` | Hold town council elections |
| `/relocatecapital` | `/movecapital` | Relocate the national capital |
| `/scandaltrial` | `/trial`, `/corruption` | Corruption trials and reputation |
| `/foreignaid` | `/aid` | Send foreign aid to allied nations |
| `/townypolitics` | `/tphelp` | List TownyPolitics commands and access administration tools |
| `/townypolitics admin mapbridge` | — | Reload MapBridge config or rebuild map markers |

-----------------------------------Permissions----------------------------------------------

Most political actions are governed automatically by Towny roles (**Nation Leader/King**, **Mayor**, **Province Governor**, **Plot Owner**, and **Resident**). Below are the command and role permissions for LuckPerms or other permission managers:

| Permission Node | Default | Description |
| :--- | :--- | :--- |
| `townypolitics.use` | `true` | Allows basic access to political GUIs, voting, and status screens |
| `townypolitics.ideology` | `true` | View `/ideology` (Editing requires Towny **Nation Leader**) |
| `townypolitics.stability` | `true` | View `/stability` and cast Approve/Disapprove citizen votes |
| `townypolitics.laws` | `true` | View `/laws` (Enacting/repealing requires Towny **Nation Leader**) |
| `townypolitics.province` | `true` | View `/province <name>` and give consent (Creating requires **Nation Leader**; taxing requires **Governor** or **Nation Leader**) |
| `townypolitics.treaty` | `true` | Propose and sign treaties via `/treaty` (Requires Towny **Nation Leader**) |
| `townypolitics.subplot` | `true` | Claim/rent 3D sub-plots (Creating/pricing requires Towny **Plot Owner** or **Mayor**) |
| `townypolitics.chronicle` | `true` | Read `/chronicle` archive and print World Chronicle newspaper books |
| `townypolitics.vote` | `true` | Vote in active elections via `/nationvote` and adjust `/electionterm` (**Nation Leader**) |
| `townypolitics.vassal` | `true` | Manage vassalage via `/vassal` (Requires Towny **Nation Leader**) |
| `townypolitics.embargo` | `true` | Place or lift sanctions via `/embargo` (Requires Towny **Nation Leader**) |
| `townypolitics.rules` | `true` | View `/townrules` and `/nationrules` (Editing requires **Mayor** or **Nation Leader**) |
| `townypolitics.propaganda` | `true` | Launch propaganda campaigns via `/propaganda` (Requires Towny **Nation Leader**) |
| `townypolitics.investigate` | `true` | Investigate scandals via `/investigate` (Requires Towny **Nation Leader**) |
| `townypolitics.exile` | `true` | Exile players or defect via `/exile` / `/defect` (Requires Towny **Nation Leader**) |
| `townypolitics.holiday` | `true` | Declare holidays via `/holiday` (Requires Towny **Nation Leader**) |
| `townypolitics.zonelaws` | `true` | Set zoning laws via `/zonelaws` (Requires Towny **Mayor**) |
| `townypolitics.monument` | `true` | Build national monuments via `/monument` (Requires Towny **Nation Leader**) |
| `townypolitics.ideologyevent` | `true` | Trigger ideology-scaled events via `/ideologyevent` (Requires **OP**) |
| `townypolitics.admin` | `op` | Full administrative access across all TownyPolitics commands |

## Configuration

The plugin creates `config.yml` and `messages.yml` in its data folder. Ranked voting is enabled by default and can be changed through `elections.ranked-voting`. Backups are stored in `plugins/TownyPolitics/backups/` and the newest 10 backups are retained by default.

### Per-Ideology Configuration

The `ideology-config:` section allows per-ideology tuning of:
- **Cost multipliers**: propaganda, scandal investigation, exile/defection, holidays, monuments
- **Election interval**: days between elections
- **Max laws**: maximum active national laws
- **Spy costs & success**: recruit cost multiplier, mission success bonus
- **Base stability**: starting stability value for nations of this ideology

Example:
```yaml
ideology-config:
  COMMUNISM:
    propaganda-cost-multiplier: 0.8
    election-interval-days: 30
    max-laws: 15
    spy-recruit-cost-multiplier: 0.8
    spy-mission-success-bonus: 0.05
    stability-base: 70.0
  # ... other ideologies
```
-----------------------------Requirements & Compatibility-----------------------------------

* **Server Software:** Paper / Purpur **1.21+ & 26.1+** (Tested on **Paper 26.1.2**)
* **Java Version:** Java **21+**
* **Required Dependency:** [Towny](https://modrinth.com) (`0.103.2.0+`)
* **Optional Integrations:** SiegeWar, Vault, QuickShop-Hikari, ChestShop

--------------------------------------Important---------------------------------------------

Note: This is an independent, unofficial third-party addon built for Towny. It is not affiliated with, endorsed by, or maintained by the TownyAdvanced team.
TownyPolitics is mantained NOT under TownyAdvanced, but by its authors.
