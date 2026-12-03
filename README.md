# TownyPolitics
---

##  Overview

**TownyPolitics** transforms Towny nations and towns into living political ecosystems. From 3-wing political ideologies and democratic elections to multi-chunk 3D apartments, provincial governors, binding diplomatic treaties, and automated SiegeWar civil wars, this addon gives server communities deep peacetime and wartime governance.

-----------------------------------Key Features---------------------------------------------

* ** 3-Wing Ideology System (`/ideology`)**
  * Choose from **9 distinct ideologies** across **Left Wing** (*Communism, Socialism, Anarchism*), **Central Wing** (*Democracy, Liberalism, Republic*), and **Right Wing** (*Ultranationalism, Fascism, Conservatism*).
  * Every ideology offers balanced mechanical pros and cons—affecting deposit taxes, daily upkeep, crop growth, SiegeWar/PvP combat damage, alliance rules, and scheduled elections.
* ** Citizen Stability & Automated Civil Wars (`/stability`)**
* ** Leadership elections with candidates, manifestos, candidate registration, and runoff elections **
* ** Political parties with memberships, leaders, and manifestos **
* ** Cabinet appointments for foreign affairs, treasury, defense, interior, and executive government
  * Citizens vote **Approve (Loyalist)** or **Disapprove (Dissident)** in an interactive GUI.
  * Dropping below **50%** or **25%** stability triggers escalating deposit tax penalties (`20%` and `50%`).
  * Falling below **10% stability** triggers a **Civil War** at Towny's `NewDayEvent`—seceding all dissident-owned plots into a new Rebel Nation and automatically launching a **SiegeWar** siege on the capital!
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

--------------------------------Commands & Aliases------------------------------------------

| Command | Aliases | Description |
| :--- | :--- | :--- |
| `/ideology` | `/nideology` | Open the 3-Wing Nation Ideology GUI |
| `/stability` | `/approval`, `/loyalty` | View Nation Stability and vote Approve/Disapprove |
| `/laws` | `/nationlaws`, `/decree` | Enact or repeal National Laws & Martial Law |
| `/province` | `/prov` | Create, view (`/province <name>`), and tax provinces |
| `/treaty` | `/diplomacy`, `/pact` | Propose and accept timed diplomatic treaties |
| `/subplot` | `/sp`, `/apartment` | Create, price, rule, and rent/buy 3D sub-plots |
| `/chronicle` | `/newspaper`, `/history` | View server history or print a newspaper book |
| `/nationvote` | `/nvote` | Cast your ballot in an active leadership election |
| `/electionterm` | `/setelectiondays` | One-time permanent election interval setup |
| `/vassal` | `/puppet` | Subjugate nations, pay tribute, or revolt |
| `/embargo` | `/sanction` | Place or lift trade sanctions on rival nations |
| `/townrules` | `/trules` | View or edit Town Rules |
| `/nationrules` | `/nrules` | View or edit Nation Rules |
| `/townblock` | `/tb`, `/plot` | Zone, sell, buy, rent, improve your townblock |
| `/war` | `/declarewar`, `/endwar` | Declare, end, or view war status |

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
| `townypolitics.admin` | `op` | Full administrative access across all TownyPolitics commands |

-----------------------------Requirements & Compatibility-----------------------------------

* **Server Software:** Paper / Purpur **1.21+ & 26.1+** (Tested on **Paper 26.1.2**)
* **Java Version:** Java **21+**
* **Required Dependency:** [Towny](https://modrinth.com) (`0.103.2.0+`)
* **Optional Integrations:** SiegeWar, Vault, QuickShop-Hikari, ChestShop

--------------------------------------Important---------------------------------------------

Note: This is an independent, unofficial third-party addon built for Towny. It is not affiliated with, endorsed by, or maintained by the TownyAdvanced team.

