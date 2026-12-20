# TownyPolitics

TownyPolitics 1.16.0 adds nation-level political systems, interactive hub GUIs, and server-wide world systems to Towny servers running Paper **1.21.* through 26.1.***.
---

## Overview

**TownyPolitics** transforms Towny nations and towns into living political ecosystems. From 3-wing political ideologies and democratic elections to multi-chunk 3D apartments, provincial governors, binding diplomatic treaties, and automated SiegeWar civil wars, this addon gives server communities deep peacetime and wartime governance.

-----------------------------------Main Features---------------------------------------------

* **Unified Political Hub GUI (`/townypolitics` / `/tpmenu`)**
  * One-click central dashboard giving players instant access to Ideologies, Stability, Laws, Elections, Provinces, World Congress, World Chronicle, and nation/town status screens without memorizing dozens of commands.
  * Full tab-completion across all 50+ commands, dynamic IDs, and clickable `[CONFIRM]` / `[CANCEL]` chat prompts for high-stakes actions.
* **3-Wing Ideology System (`/ideology`)**
  * Choose from **9 distinct ideologies** across **Left Wing** (*Communism, Socialism, Anarchism*), **Central Wing** (*Democracy, Liberalism, Republic*), and **Right Wing** (*Ultranationalism, Fascism, Conservatism*), plus **27 specialized Sub-Ideologies**.
  * Every ideology and sub-ideology offers balanced mechanical pros and cons—affecting deposit taxes, daily upkeep, crop growth, SiegeWar/PvP combat damage, alliance rules, and scheduled elections.
* **Citizen Stability & Automated Civil Wars (`/stability`)**
  * Citizens vote **Approve (Loyalist)** or **Disapprove (Dissident)** in an interactive GUI.
  * Stability dynamically integrates active **Holidays**, **Propaganda campaigns**, **Scandals**, **National Monuments**, **World Wonders**, **Global Events**, and **World Congress resolutions**.
  * Dropping below **50%** or **25%** stability triggers escalating deposit tax penalties (`20%` and `50%`).
  * Falling below **10% stability** triggers a **Civil War** at Towny's `NewDayEvent`—seceding all dissident-owned plots into a new Rebel Nation and automatically launching a **SiegeWar** siege on the capital!
* **Leadership Elections & Political Parties (`/nationvote`, `/politics`)**
  * Supports both single-choice and ranked-choice runoff elections, candidate manifestos, political parties, cabinet appointments, legislative bills, coalition governments, and motions of no confidence.
* **Provinces & Dual-Tax Governance (`/province`)**
  * Group towns under an appointed **Governor** with `/town`-style status screens (`/province <name>`), provincial treasuries, specializations, and public works projects.
  * **Ideology-Driven Consent:** Left & Right-Wing leaders create provinces and adjust taxes by decree, while **Central-Wing** nations require democratic consent from Mayors and Governors.
  * Supports Governor provincial taxes (up to **50%**) and locked **Nation Override Taxes**.
* **Binding Diplomatic Treaties (`/treaty`)**
  * Sign timed agreements between nations: **Non-Aggression Pacts (`NAP`)**, **Formal Ceasefires (`CEASEFIRE`)**, **Peace Treaties (`PEACE`)**, **Open-Border Agreements (`OPEN_BORDERS`)**, **Mutual Defense Treaties (`MDT`)**, and **Alliances (`ALLIANCE`)**.
* **National Laws & Martial Law (`/laws`, `/martiallaw`)**
  * Enact up to **1 law during peacetime** and **2 laws during wartime** via an interactive GUI—including **Martial Law** (suspends elections for Central-Wing nations while under siege), **Desperate Measures**, **War Economy**, **Forced Conscription**, **Agricultural Subsidies**, and **State Censorship**.
* **Town Council & Budget (`/politics town`)**
  * Mayors appoint town council roles: **Sheriff**, **Treasurer**, **Clerk**, **Builder**.
  * Allocate town treasury across **Infrastructure**, **Defense**, **Public Works**, and **Emergency** budget categories.
* **War & Conquest System (`/war`, `/conquest`, `/occupation`)**
  * Declare war on rival nations, track **war score**, occupy territories, manage occupation loyalty, appoint puppet governors, and end wars.
* **Townblock Management (`/townblock`)**
  * Zone townblocks (Residential, Commercial, Industrial, Agricultural, Government).
  * Sell, buy, rent, and improve townblocks with automatic rent expiration and audit logging.
  * Improvements: Paved Road, Street Lighting, Fencing, Drainage.
* **Multi-Chunk 3D Sub-Plots & Apartments (`/subplot`)**
  * Define custom **3D bounding boxes of unlimited size** across single or multiple chunks for apartments, hotel rooms, or penthouses with 3D particle borders (`/subplot view <name>`).
  * Plot owners control sale vs. 24-hour rent modes, custom pricing, and mandatory rules buyers must accept before claiming.
* **The World Chronicle (`/chronicle`)**
  * Automatically logs major server history (towns founded/fallen, wars declared, civil wars, elections) into a filterable in-game archive GUI and printable **Written Book** newspapers (`/chronicle book [page]`).
* **Vassalage, Embargoes & Custom Rules (`/vassal`, `/embargo`, `/townrules`, `/nationrules`)**
  * Subjugate rival nations for daily tribute, enforce trade sanctions on chest shops and teleports, and display clickable town/nation rulebooks directly in `/town` and `/nation`.
* **Server Seasons & Global Events (`/season`, `/event`, `/ideologyevent`)**
  * Spring, Summer, Autumn, Winter cycle automatically every 30 days, each modifying crop growth, upkeep costs, and mob spawn rates server-wide.
  * Plague, Famine, Golden Age, Great Depression, Meteor Strike, and Ideology-Scaled Events strike the server with timed durations and server-wide effects.
* **World Wonders, Capital Projects & National Monuments (`/wonder`, `/capital`, `/monument`)**
  * Cooperatively fund server-wide World Wonders (*Great Library, Colossus, Internet, Space Elevator*), build National Capital Projects, or construct unique National Monuments for permanent passive buffs.
* **Embassies, Espionage, Propaganda & Scandals (`/embassy`, `/spy`, `/propaganda`, `/investigate`)**
  * Establish embassies, recruit spies for covert missions, run propaganda campaigns, and investigate or expose rival scandals.
* **Server Market, Infrastructure & Transport (`/market`, `/infrastructure`, `/transport`)**
  * Trade items on the server market, build railways/roads/bridges for trade route bonuses, and set up cross-world teleport pads.
* **Exile, Defection, Holidays, Justice, Research & Achievements (`/exile`, `/defect`, `/holiday`, `/justice`, `/research`, `/achievements`)**
  * Exile dissidents, defect to rival nations, declare national holidays, hold trials, research technologies, and unlock national achievements & titles.
* **Integrations (`economy-hooks`, `map-bridge`, `discordsrv`, `siegewar`, `PlaceholderAPI`)**
  * Reflection-based hooks for **QuickShop / QuickShop-Hikari**, **ChestShop**, **Dynmap**, **BlueMap**, **Squaremap**, **Pl3xMap**, **DiscordSRV**, **SiegeWar**, and **PlaceholderAPI**.

--------------------------------Commands & Aliases------------------------------------------

| Command | Aliases | Description |
| :--- | :--- | :--- |
| `/townypolitics` | `/tphelp`, `/tpmenu` | Open the TownyPolitics Hub GUI, browse paginated help (`/tphelp <page>`), or run admin commands |
| `/ideology` | `/nideology` | Open the 3-Wing Nation Ideology GUI or switch sub-ideologies (`/ideology sub`) |
| `/stability` | `/approval`, `/loyalty` | View Nation Stability and vote Approve/Disapprove |
| `/laws` | `/nationlaws`, `/decree` | Enact or repeal National Laws & Martial Law |
| `/province` | `/prov` | Open Province GUI (`/province gui`), create, view (`/province <name>`), and tax provinces |
| `/treaty` | `/diplomacy`, `/pact` | Propose, vote on, and accept timed diplomatic treaties |
| `/subplot` | `/sp`, `/apartment` | Create, visualize, price, rule, and rent/buy 3D sub-plots |
| `/chronicle` | `/newspaper`, `/history` | View filterable server history or print a newspaper book (`/chronicle book [page]`) |
| `/congress` | `/un`, `/worldcongress` | Attend the World Congress, vote on resolutions, configure assembly |
| `/politics` | `/party`, `/government` | Manage parties, candidates, cabinet, legislature, coalitions, confidence motions, and town councils |
| `/nationvote` | `/nvote` | Cast or withdraw your ballot in an active leadership election |
| `/electionterm` | `/setelectiondays` | One-time permanent election interval setup |
| `/vassal` | `/puppet` | Subjugate nations, manage autonomy/tribute caps, pay tribute, or revolt |
| `/embargo` | `/sanction` | Place or lift trade sanctions on rival nations |
| `/townrules` | `/trules` | View or edit Town Rules |
| `/nationrules` | `/nrules` | View or edit Nation Rules |
| `/referendum` | `/ref`, `/vote` | Call, vote on, or conclude nation referendums |
| `/martiallaw` | `/ml` | Declare, lift, or inspect timed martial law |
| `/trade` | `/traderoute` | Establish, list, or remove inter-nation trade routes |
| `/conquest` | `/occupy`, `/liberate` | Occupy or liberate rival nations |
| `/townblock` | `/tb`, `/plot` | Zone, sell, buy, rent, and improve your townblock |
| `/war` | `/declarewar`, `/endwar` | Declare, end, or view war status |
| `/season` | `/seasons` | View or manage server seasons (Admin) |
| `/event` | `/globalevent` | View or manage global events (Admin) |
| `/wonder` | `/wonders` | View, contribute to, or list world wonders |
| `/embassy` | `/embassies` | Build and manage embassies between nations |
| `/spy` | `/espionage` | Recruit and manage spies for espionage missions |
| `/market` | `/tradepost` | Buy and sell items on the server-wide market |
| `/infrastructure` | `/infra` | Build railways, roads, and bridges for trade bonuses |
| `/transport` | `/teleport`, `/travel` | Build and use cross-world teleport pads and fast travel |
| `/capital` | `/capitalproject` | Fund and manage national capital projects |
| `/alliance` | `/federation` | Create and manage multi-nation alliances |
| `/draft` | `/conscription` | Mobilize and demobilize conscripts for war |
| `/customs` | `/tariff` | Set and manage nation-specific or global import tariffs |
| `/tradebloc` | `/bloc` | Create and manage free-trade blocs between nations |
| `/propaganda` | `/prop` | Launch and counter propaganda campaigns |
| `/investigate` | `/scandal` | Investigate rival nations for scandals and expose/suppress them |
| `/zonelaws` | `/zoning` | Set town zoning laws and plot-use restrictions |
| `/exile` | `/defect` | Exile players from your nation or defect to another nation |
| `/holiday` | `/fest` | Declare and manage national holidays |
| `/monument` | `/monuments` | Build and manage unique national monuments |
| `/ideologyevent` | `/ievent` | Trigger ideology-scaled global events (Admin) |
| `/justice` | `/court`, `/trial` | File cases, sentence, and parole criminals |
| `/research` | `/tech`, `/science` | Research national technologies |
| `/occupation` | `/occupymanage` | Manage occupied nations, loyalty, and puppet governors |
| `/achievements` | `/titles`, `/milestones` | View nation achievements and titles |
| `/feudalvassal` | `/feudal`, `/vassalchain` | Manage feudal vassal chains |
| `/cabinet` | `/ministry`, `/ministries` | Manage national cabinet and ministries |
| `/charter` | `/constitution` | Create and manage town charters |
| `/towncouncil` | `/townelection` | Hold town council elections |
| `/relocatecapital` | `/movecapital` | Relocate the national capital |
| `/scandaltrial` | `/corruption` | Hold corruption trials and manage reputation |
| `/foreignaid` | `/aid` | Send foreign aid to other nations |

-----------------------------------Permissions----------------------------------------------

Most political actions are governed automatically by Towny roles (**Nation Leader/King**, **Mayor**, **Province Governor**, **Plot Owner**, and **Resident**).

| Permission Node | Default | Description |
| :--- | :--- | :--- |
| `townypolitics.use` | `true` | Allows access to the TownyPolitics Hub GUI (`/tpmenu`), political GUIs, voting, and status screens |
| `townypolitics.admin` | `op` | Full administrative access across `/townypolitics admin`, `/congress admin`, `/season`, `/event`, and `/ideologyevent` |

-----------------------------Requirements & Compatibility-----------------------------------

* **Server Software:** Paper / Purpur **1.21.* through 26.1.***
* **Java Version:** Java **21+** (Compiled targeting Java 21 bytecode for universal compatibility with Java 21 and Java 25 runtimes)
* **Required Dependency:** [Towny](https://modrinth.com/plugin/towny) (`0.103.2.0+`)
* **Optional Integrations:** SiegeWar, Vault, QuickShop-Hikari, ChestShop, PlaceholderAPI, DiscordSRV, Dynmap, BlueMap, Squaremap, Pl3xMap

--------------------------------------Important---------------------------------------------

Note: This is an independent, unofficial third-party addon built for Towny. It is not affiliated with, endorsed by, or maintained by the TownyAdvanced team.
