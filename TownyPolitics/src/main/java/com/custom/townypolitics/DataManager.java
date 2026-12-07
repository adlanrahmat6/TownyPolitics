package com.custom.townypolitics;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.*;

public class DataManager {

    private final TownyPolitics plugin;
    private final File dataFile;
    private FileConfiguration data;

    public DataManager(TownyPolitics plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "data.yml");
        if (!dataFile.exists()) {
            try {
                dataFile.getParentFile().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create data.yml!");
            }
        }
        this.data = YamlConfiguration.loadConfiguration(dataFile);
        createBackup();
        migrateData();
    }

    private void createBackup() {
        createDataBackup();
    }

    public Optional<File> createDataBackup() {
        return createDataBackup(false);
    }

    private Optional<File> createDataBackup(boolean force) {
        if (!force && !plugin.getConfig().getBoolean("backups.enabled", true)) return Optional.empty();
        if (!dataFile.exists()) return Optional.empty();
        File backupDir = new File(plugin.getDataFolder(), "backups");
        if (!backupDir.exists() && !backupDir.mkdirs()) {
            plugin.getLogger().warning("Could not create the TownyPolitics backup directory.");
            return Optional.empty();
        }
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HHmmss_SSS").format(new Date());
        File backup = new File(backupDir, "data-" + stamp + ".yml");
        try {
            Files.copy(dataFile.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            pruneBackups(backupDir);
            return Optional.of(backup);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not back up data.yml: " + e.getMessage());
            return Optional.empty();
        }
    }

    public List<File> listDataBackups() {
        File backupDir = new File(plugin.getDataFolder(), "backups");
        File[] backups = backupDir.listFiles((dir, name) ->
                name.matches("data-[0-9]{4}-[0-9]{2}-[0-9]{2}_[0-9]{6}(?:_[0-9]{3})?\\.yml"));
        if (backups == null) return List.of();
        Arrays.sort(backups, Comparator.comparingLong(File::lastModified).reversed());
        return List.of(backups);
    }

    public void restoreDataBackup(String fileName) throws IOException {
        if (fileName == null || !fileName.matches("data-[0-9]{4}-[0-9]{2}-[0-9]{2}_[0-9]{6}(?:_[0-9]{3})?\\.yml")) {
            throw new IOException("Invalid backup file name.");
        }
        Path backupDir = new File(plugin.getDataFolder(), "backups").toPath().toRealPath();
        Path backupPath = backupDir.resolve(fileName).normalize();
        if (!backupPath.getParent().equals(backupDir) || !Files.isRegularFile(backupPath)
                || !backupPath.toRealPath().getParent().equals(backupDir)) {
            throw new IOException("Backup file not found.");
        }
        YamlConfiguration restored = new YamlConfiguration();
        try {
            restored.load(backupPath.toFile());
        } catch (org.bukkit.configuration.InvalidConfigurationException e) {
            throw new IOException("Backup contains invalid YAML.", e);
        }
        List<String> validationErrors = validateData(restored, false);
        if (!validationErrors.isEmpty()) {
            throw new IOException("Backup data is invalid: " + String.join("; ", validationErrors));
        }
        byte[] backupContents = Files.readAllBytes(backupPath);
        if (dataFile.exists() && createDataBackup(true).isEmpty()) {
            throw new IOException("Could not create a safety backup before restoring.");
        }
        Files.write(dataFile.toPath(), backupContents);
        data = restored;
        migrateData();
    }

    public Optional<File> exportData() {
        File exportDir = new File(plugin.getDataFolder(), "exports");
        if (!exportDir.exists() && !exportDir.mkdirs()) {
            plugin.getLogger().warning("Could not create the TownyPolitics export directory.");
            return Optional.empty();
        }
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HHmmss_SSS").format(new Date());
        File exportFile = new File(exportDir, "data-" + stamp + ".yml");
        try {
            data.save(exportFile);
            return Optional.of(exportFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not export data.yml: " + e.getMessage());
            return Optional.empty();
        }
    }

    public String inspectData() {
        ConfigurationSection nations = data.getConfigurationSection("nation");
        int nationCount = nations == null ? 0 : nations.getKeys(false).size();
        return "schema=" + data.getInt("meta.data-version", 0)
                + ", nations=" + nationCount
                + ", chronicleEntries=" + getChronicleEntries().size()
                + ", treaties=" + (data.getConfigurationSection("treaties") == null
                ? 0 : data.getConfigurationSection("treaties").getKeys(false).size());
    }

    public List<String> validateData() {
        return validateData(data, true);
    }

    private List<String> validateData(FileConfiguration source, boolean requireCurrentSchema) {
        List<String> errors = new ArrayList<>();
        int version = source.getInt("meta.data-version", 0);
        if ((requireCurrentSchema && version < 1) || version > 2) {
            errors.add("Unsupported data schema version: " + version);
        }
        ConfigurationSection nations = source.getConfigurationSection("nation");
        if (nations != null) {
            for (String key : nations.getKeys(false)) {
                try {
                    UUID.fromString(key);
                } catch (IllegalArgumentException e) {
                    errors.add("Invalid nation UUID: " + key);
                }
                ConfigurationSection ballots = source.getConfigurationSection("nation." + key + ".ranked-votes");
                if (ballots != null) {
                    for (String voter : ballots.getKeys(false)) {
                        try {
                            UUID.fromString(voter);
                        } catch (IllegalArgumentException e) {
                            errors.add("Invalid voter UUID in nation " + key + ": " + voter);
                        }
                        for (String candidate : source.getStringList("nation." + key + ".ranked-votes." + voter)) {
                            try {
                                UUID.fromString(candidate);
                            } catch (IllegalArgumentException e) {
                                errors.add("Invalid candidate UUID in ballot for " + voter + ": " + candidate);
                            }
                        }
                    }
                }
            }
        }
        return errors;
    }

    private void pruneBackups(File backupDir) {
        File[] backups = backupDir.listFiles((dir, name) -> name.startsWith("data-") && name.endsWith(".yml"));
        int keep = plugin.getConfig().getInt("backups.keep-count", 10);
        if (backups == null || backups.length <= keep) return;
        Arrays.sort(backups, Comparator.comparingLong(File::lastModified));
        for (int i = 0; i < backups.length - keep; i++) {
            if (!backups[i].delete()) plugin.getLogger().warning("Could not prune backup " + backups[i].getName());
        }
    }

    public void migrateData() {
        int version = data.getInt("meta.data-version", 0);
        if (version < 1) {
            data.set("meta.data-version", 1);
            data.set("meta.last-migrated", System.currentTimeMillis());
            plugin.getLogger().info("Migrated TownyPolitics data to schema 1.");
            version = 1;
        }
        if (version < 2) {
            ConfigurationSection nations = data.getConfigurationSection("nation");
            if (nations != null) {
                for (String nation : nations.getKeys(false)) {
                    ConfigurationSection ballots = data.getConfigurationSection("nation." + nation + ".votes");
                    if (ballots == null) continue;
                    for (String voter : ballots.getKeys(false)) {
                        String candidate = ballots.getString(voter);
                        if (candidate == null || candidate.isBlank()) continue;
                        data.set("nation." + nation + ".ranked-votes." + voter, List.of(candidate));
                    }
                }
            }
            data.set("meta.data-version", 2);
            data.set("meta.last-migrated", System.currentTimeMillis());
            plugin.getLogger().info("Migrated TownyPolitics data to schema 2.");
        }
        if (data.getInt("meta.data-version", 0) != version || version < 2) {
            saveData();
        }
    }

    public void saveData() {
        try {
            data.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save data.yml!");
        }
    }

    // --- Rules ---
    public List<String> getRules(String type, UUID uuid) {
        return data.getStringList(type + "." + uuid + ".rules");
    }

    public void addRule(String type, UUID uuid, String rule) {
        List<String> rules = new ArrayList<>(getRules(type, uuid));
        rules.add(rule);
        data.set(type + "." + uuid + ".rules", rules);
        saveData();
    }

    public void removeRule(String type, UUID uuid, int index) {
        List<String> rules = new ArrayList<>(getRules(type, uuid));
        if (index >= 0 && index < rules.size()) {
            rules.remove(index);
            data.set(type + "." + uuid + ".rules", rules);
            saveData();
        }
    }

    // --- Ideologies ---
    public Ideology getIdeology(UUID nationUuid) {
        String raw = data.getString("nation." + nationUuid + ".ideology",
                plugin.getConfig().getString("default-ideology", "NONE"));
        return Ideology.fromString(raw);
    }

    public void setIdeology(UUID nationUuid, Ideology ideology) {
        data.set("nation." + nationUuid + ".ideology", ideology.name());
        data.set("nation." + nationUuid + ".sub-ideology", null);
        if (ideology.hasElections() && getLastElectionTime(nationUuid) == 0L) {
            setLastElectionTime(nationUuid, System.currentTimeMillis());
        }
        saveData();
    }

    public SubIdeology getSubIdeology(UUID nationUuid) {
        return SubIdeology.fromString(data.getString("nation." + nationUuid + ".sub-ideology"));
    }

    public void setSubIdeology(UUID nationUuid, SubIdeology subIdeology) {
        data.set("nation." + nationUuid + ".sub-ideology", subIdeology.name());
        saveData();
    }

    // --- Political Parties ---
    public List<String> getPartyNames(UUID nationUuid) {
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".parties");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public boolean partyExists(UUID nationUuid, String partyName) {
        return data.contains("nation." + nationUuid + ".parties." + partyName);
    }

    public void createParty(UUID nationUuid, String partyName, UUID leaderUuid, String manifesto) {
        String base = "nation." + nationUuid + ".parties." + partyName;
        data.set(base + ".leader", leaderUuid.toString());
        data.set(base + ".manifesto", manifesto);
        data.set(base + ".members", List.of(leaderUuid.toString()));
        saveData();
    }

    public void setPartyManifesto(UUID nationUuid, String partyName, String manifesto) {
        data.set("nation." + nationUuid + ".parties." + partyName + ".manifesto", manifesto);
        saveData();
    }

    public String getPartyManifesto(UUID nationUuid, String partyName) {
        return data.getString("nation." + nationUuid + ".parties." + partyName + ".manifesto", "");
    }

    public UUID getPartyLeader(UUID nationUuid, String partyName) {
        String raw = data.getString("nation." + nationUuid + ".parties." + partyName + ".leader");
        try {
            return raw == null ? null : UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public List<UUID> getPartyMembers(UUID nationUuid, String partyName) {
        List<UUID> result = new ArrayList<>();
        for (String raw : data.getStringList("nation." + nationUuid + ".parties." + partyName + ".members")) {
            try {
                result.add(UUID.fromString(raw));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return result;
    }

    public void setPartyMembers(UUID nationUuid, String partyName, List<UUID> members) {
        List<String> values = new ArrayList<>();
        for (UUID member : members) values.add(member.toString());
        data.set("nation." + nationUuid + ".parties." + partyName + ".members", values);
        saveData();
    }

    public void deleteParty(UUID nationUuid, String partyName) {
        data.set("nation." + nationUuid + ".parties." + partyName, null);
        saveData();
    }

    public String getPartyForMember(UUID nationUuid, UUID residentUuid) {
        for (String party : getPartyNames(nationUuid)) {
            if (getPartyMembers(nationUuid, party).contains(residentUuid)) return party;
        }
        return null;
    }

    public void setPartySeats(UUID nationUuid, String partyName, int seats) {
        data.set("nation." + nationUuid + ".parties." + partyName + ".seats", Math.max(0, seats));
        saveData();
    }

    public int getPartySeats(UUID nationUuid, String partyName) {
        return data.getInt("nation." + nationUuid + ".parties." + partyName + ".seats", 0);
    }

    public void setIndependentSeats(UUID nationUuid, int seats) {
        data.set("nation." + nationUuid + ".legislature.independent-seats", Math.max(0, seats));
        saveData();
    }

    public int getIndependentSeats(UUID nationUuid) {
        return data.getInt("nation." + nationUuid + ".legislature.independent-seats", 0);
    }

    public void setCoalition(UUID nationUuid, List<String> parties) {
        data.set("nation." + nationUuid + ".government.coalition", parties);
        data.set("nation." + nationUuid + ".government.type", parties.size() >= 2 ? "COALITION" : "SINGLE_PARTY");
        saveData();
    }

    public List<String> getCoalition(UUID nationUuid) {
        return data.getStringList("nation." + nationUuid + ".government.coalition");
    }

    public String getGovernmentType(UUID nationUuid) {
        return data.getString("nation." + nationUuid + ".government.type", "SINGLE_PARTY");
    }

    public void startConfidenceMotion(UUID nationUuid, UUID proposerUuid) {
        String base = "nation." + nationUuid + ".confidence";
        data.set(base + ".status", "VOTING");
        data.set(base + ".proposer", proposerUuid.toString());
        data.set(base + ".started", System.currentTimeMillis());
        data.set(base + ".votes", null);
        saveData();
    }

    public String getConfidenceStatus(UUID nationUuid) {
        return data.getString("nation." + nationUuid + ".confidence.status", "NONE");
    }

    public void castConfidenceVote(UUID nationUuid, UUID voterUuid, boolean support) {
        data.set("nation." + nationUuid + ".confidence.votes." + voterUuid, support);
        saveData();
    }

    public Map<UUID, Boolean> getConfidenceVotes(UUID nationUuid) {
        Map<UUID, Boolean> votes = new LinkedHashMap<>();
        ConfigurationSection section = data.getConfigurationSection("nation." + nationUuid + ".confidence.votes");
        if (section == null) return votes;
        for (String voter : section.getKeys(false)) {
            try {
                votes.put(UUID.fromString(voter), section.getBoolean(voter));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return votes;
    }

    public void concludeConfidenceMotion(UUID nationUuid, boolean passed) {
        data.set("nation." + nationUuid + ".confidence.status", passed ? "CONFIDENCE_PASSED" : "CONFIDENCE_FAILED");
        saveData();
    }

    // --- Cabinet, Legislature, and Public Offices ---
    public void setCabinetMember(UUID nationUuid, String role, UUID residentUuid) {
        data.set("nation." + nationUuid + ".cabinet." + role, residentUuid == null ? null : residentUuid.toString());
        saveData();
    }

    public UUID getCabinetMember(UUID nationUuid, String role) {
        String raw = data.getString("nation." + nationUuid + ".cabinet." + role);
        try {
            return raw == null ? null : UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public Map<String, UUID> getCabinet(UUID nationUuid) {
        Map<String, UUID> result = new LinkedHashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".cabinet");
        if (sec == null) return result;
        for (String role : sec.getKeys(false)) {
            UUID member = getCabinetMember(nationUuid, role);
            if (member != null) result.put(role, member);
        }
        return result;
    }

    public void setLegislatureSeats(UUID nationUuid, int seats) {
        data.set("nation." + nationUuid + ".legislature.seats", Math.max(1, seats));
        saveData();
    }

    public int getLegislatureSeats(UUID nationUuid) {
        return data.getInt("nation." + nationUuid + ".legislature.seats", 5);
    }

    public void setLegislator(UUID nationUuid, int seat, UUID residentUuid) {
        data.set("nation." + nationUuid + ".legislature.members." + seat, residentUuid == null ? null : residentUuid.toString());
        saveData();
    }

    public Map<Integer, UUID> getLegislators(UUID nationUuid) {
        Map<Integer, UUID> result = new LinkedHashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".legislature.members");
        if (sec == null) return result;
        for (String seat : sec.getKeys(false)) {
            try {
                result.put(Integer.parseInt(seat), UUID.fromString(sec.getString(seat)));
            } catch (Exception ignored) {
            }
        }
        return result;
    }

    public String proposeBill(UUID nationUuid, String title, String text, UUID proposerUuid) {
        String baseId = title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        if (baseId.isBlank()) baseId = "bill";
        String id = baseId;
        int suffix = 2;
        while (data.contains("nation." + nationUuid + ".legislature.bills." + id)) {
            id = baseId + "-" + suffix++;
        }
        String base = "nation." + nationUuid + ".legislature.bills." + id;
        data.set(base + ".title", title);
        data.set(base + ".text", text);
        data.set(base + ".proposer", proposerUuid.toString());
        data.set(base + ".status", "VOTING");
        data.set(base + ".votes", null);
        saveData();
        return id;
    }

    public ConfigurationSection getBill(UUID nationUuid, String billId) {
        return data.getConfigurationSection("nation." + nationUuid + ".legislature.bills." + billId);
    }

    public ConfigurationSection getBills(UUID nationUuid) {
        return data.getConfigurationSection("nation." + nationUuid + ".legislature.bills");
    }

    public void castLegislativeVote(UUID nationUuid, String billId, UUID voterUuid, boolean support) {
        data.set("nation." + nationUuid + ".legislature.bills." + billId + ".votes." + voterUuid, support);
        saveData();
    }

    // --- Elections ---
    public int getElectionIntervalDays(UUID nationUuid) {
        return data.getInt("nation." + nationUuid + ".election-interval-days",
                plugin.getConfig().getInt("elections.default-interval-days", 30));
    }

    public boolean hasChangedElectionInterval(UUID nationUuid) {
        return data.getBoolean("nation." + nationUuid + ".election-interval-locked", false);
    }

    public void setElectionIntervalDaysOnce(UUID nationUuid, int days) {
        data.set("nation." + nationUuid + ".election-interval-days", days);
        data.set("nation." + nationUuid + ".election-interval-locked", true);
        saveData();
    }

    public long getLastElectionTime(UUID nationUuid) {
        return data.getLong("nation." + nationUuid + ".last-election", 0L);
    }

    public void setLastElectionTime(UUID nationUuid, long timestamp) {
        data.set("nation." + nationUuid + ".last-election", timestamp);
        saveData();
    }

    public boolean isElectionActive(UUID nationUuid) {
        return data.getBoolean("nation." + nationUuid + ".election-active", false);
    }

    public long getElectionStartTime(UUID nationUuid) {
        return data.getLong("nation." + nationUuid + ".election-start", 0L);
    }

    public void startElection(UUID nationUuid) {
        data.set("nation." + nationUuid + ".election-active", true);
        data.set("nation." + nationUuid + ".election-start", System.currentTimeMillis());
        data.set("nation." + nationUuid + ".votes", null);
        data.set("nation." + nationUuid + ".ranked-votes", null);
        saveData();
    }

    public void endElection(UUID nationUuid) {
        data.set("nation." + nationUuid + ".election-active", false);
        data.set("nation." + nationUuid + ".last-election", System.currentTimeMillis());
        data.set("nation." + nationUuid + ".votes", null);
        data.set("nation." + nationUuid + ".ranked-votes", null);
        data.set("nation." + nationUuid + ".candidates", null);
        saveData();
    }

    public void registerCandidate(UUID nationUuid, UUID candidateUuid, String manifesto) {
        data.set("nation." + nationUuid + ".candidates." + candidateUuid + ".manifesto", manifesto);
        data.set("nation." + nationUuid + ".candidates." + candidateUuid + ".registered", System.currentTimeMillis());
        saveData();
    }

    public void withdrawCandidate(UUID nationUuid, UUID candidateUuid) {
        data.set("nation." + nationUuid + ".candidates." + candidateUuid, null);
        saveData();
    }

    public void clearCandidates(UUID nationUuid) {
        data.set("nation." + nationUuid + ".candidates", null);
        saveData();
    }

    public Map<UUID, String> getCandidates(UUID nationUuid) {
        Map<UUID, String> result = new LinkedHashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".candidates");
        if (sec == null) return result;
        for (String key : sec.getKeys(false)) {
            try {
                result.put(UUID.fromString(key), sec.getString(key + ".manifesto", "No campaign manifesto."));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return result;
    }

    public String getCandidateManifesto(UUID nationUuid, UUID candidateUuid) {
        return data.getString("nation." + nationUuid + ".candidates." + candidateUuid + ".manifesto",
                "No campaign manifesto.");
    }

    public void castVote(UUID nationUuid, UUID voterUuid, UUID candidateUuid) {
        data.set("nation." + nationUuid + ".votes." + voterUuid, candidateUuid.toString());
        data.set("nation." + nationUuid + ".ranked-votes." + voterUuid, null);
        saveData();
    }

    public void castRankedVote(UUID nationUuid, UUID voterUuid, List<UUID> candidateUuids) {
        List<String> ballot = candidateUuids.stream().distinct().map(UUID::toString).toList();
        data.set("nation." + nationUuid + ".ranked-votes." + voterUuid, ballot);
        if (ballot.isEmpty()) {
            data.set("nation." + nationUuid + ".votes." + voterUuid, null);
        } else {
            data.set("nation." + nationUuid + ".votes." + voterUuid, ballot.get(0));
        }
        saveData();
    }

    public void withdrawVote(UUID nationUuid, UUID voterUuid) {
        data.set("nation." + nationUuid + ".votes." + voterUuid, null);
        data.set("nation." + nationUuid + ".ranked-votes." + voterUuid, null);
        saveData();
    }

    public Map<UUID, List<UUID>> getRankedVotes(UUID nationUuid) {
        Map<UUID, List<UUID>> ballots = new LinkedHashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".ranked-votes");
        if (sec != null) {
            for (String voterKey : sec.getKeys(false)) {
                try {
                    List<UUID> ballot = new ArrayList<>();
                    for (String candidate : sec.getStringList(voterKey)) {
                        try {
                            UUID candidateUuid = UUID.fromString(candidate);
                            if (!ballot.contains(candidateUuid)) ballot.add(candidateUuid);
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                    ballots.put(UUID.fromString(voterKey), ballot);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        ConfigurationSection legacy = data.getConfigurationSection("nation." + nationUuid + ".votes");
        if (legacy != null) {
            for (String voterKey : legacy.getKeys(false)) {
                try {
                    UUID voter = UUID.fromString(voterKey);
                    if (ballots.containsKey(voter)) continue;
                    String candidate = legacy.getString(voterKey);
                    if (candidate != null) ballots.put(voter, List.of(UUID.fromString(candidate)));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return ballots;
    }

    public long getScheduledElectionTime(UUID nationUuid) {
        return data.getLong("nation." + nationUuid + ".election-scheduled", 0L);
    }

    public void setScheduledElectionTime(UUID nationUuid, long timestamp) {
        data.set("nation." + nationUuid + ".election-scheduled", timestamp > 0L ? timestamp : null);
        saveData();
    }

    public Map<UUID, Integer> getVoteCounts(UUID nationUuid) {
        Map<UUID, Integer> counts = new HashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".votes");
        if (sec == null) return counts;
        for (String voterKey : sec.getKeys(false)) {
            String targetStr = sec.getString(voterKey);
            if (targetStr != null) {
                UUID target = UUID.fromString(targetStr);
                counts.put(target, counts.getOrDefault(target, 0) + 1);
            }
        }
        return counts;
    }

    // --- Vassalage ---
    public UUID getOverlord(UUID vassalUuid) {
        String raw = data.getString("nation." + vassalUuid + ".overlord");
        return (raw != null && !raw.isEmpty()) ? UUID.fromString(raw) : null;
    }

    public void setOverlord(UUID vassalUuid, UUID overlordUuid) {
        if (overlordUuid == null) {
            data.set("nation." + vassalUuid + ".overlord", null);
            data.set("nation." + vassalUuid + ".last-tribute", null);
            data.set("nation." + vassalUuid + ".vassal-autonomy", null);
            data.set("nation." + vassalUuid + ".tribute-cap-percent", null);
        } else {
            data.set("nation." + vassalUuid + ".overlord", overlordUuid.toString());
            data.set("nation." + vassalUuid + ".last-tribute", System.currentTimeMillis());
            data.set("nation." + vassalUuid + ".vassal-autonomy",
                    data.getString("nation." + vassalUuid + ".vassal-autonomy", "PROTECTED"));
        }
        saveData();
    }

    public String getVassalAutonomy(UUID vassalUuid) {
        return data.getString("nation." + vassalUuid + ".vassal-autonomy", "PROTECTED");
    }

    public void setVassalAutonomy(UUID vassalUuid, String autonomy) {
        data.set("nation." + vassalUuid + ".vassal-autonomy", autonomy);
        saveData();
    }

    public double getVassalTributeCapPercent(UUID vassalUuid) {
        return data.getDouble("nation." + vassalUuid + ".tribute-cap-percent", 100.0);
    }

    public void setVassalTributeCapPercent(UUID vassalUuid, double percent) {
        data.set("nation." + vassalUuid + ".tribute-cap-percent", percent);
        saveData();
    }

    public List<UUID> getVassals(UUID overlordUuid) {
        List<UUID> result = new ArrayList<>();
        ConfigurationSection sec = data.getConfigurationSection("nation");
        if (sec == null) return result;
        for (String key : sec.getKeys(false)) {
            String ov = sec.getString(key + ".overlord");
            if (ov != null && ov.equals(overlordUuid.toString())) {
                result.add(UUID.fromString(key));
            }
        }
        return result;
    }

    public long getLastTributeTime(UUID vassalUuid) {
        return data.getLong("nation." + vassalUuid + ".last-tribute", System.currentTimeMillis());
    }

    public void setLastTributeTime(UUID vassalUuid, long time) {
        data.set("nation." + vassalUuid + ".last-tribute", time);
        saveData();
    }

    // --- Trade Embargoes ---
    public List<String> getEmbargoes(UUID nationUuid) {
        return data.getStringList("nation." + nationUuid + ".embargoes");
    }

    public boolean isEmbargoedBy(UUID sanctioningNationUuid, UUID targetNationUuid) {
        return getEmbargoes(sanctioningNationUuid).contains(targetNationUuid.toString());
    }

    public void addEmbargo(UUID sanctioningNationUuid, UUID targetNationUuid) {
        List<String> list = new ArrayList<>(getEmbargoes(sanctioningNationUuid));
        if (!list.contains(targetNationUuid.toString())) {
            list.add(targetNationUuid.toString());
            data.set("nation." + sanctioningNationUuid + ".embargoes", list);
            saveData();
        }
    }

    public void removeEmbargo(UUID sanctioningNationUuid, UUID targetNationUuid) {
        List<String> list = new ArrayList<>(getEmbargoes(sanctioningNationUuid));
        if (list.remove(targetNationUuid.toString())) {
            data.set("nation." + sanctioningNationUuid + ".embargoes", list);
            saveData();
        }
    }

    // --- Stability & Citizen Loyalty ---
    public void setCitizenVote(UUID nationUuid, UUID residentUuid, boolean approve) {
        data.set("nation." + nationUuid + ".stability-votes." + residentUuid, approve ? "APPROVE" : "DISAPPROVE");
        saveData();
    }

    public String getCitizenVote(UUID nationUuid, UUID residentUuid) {
        return data.getString("nation." + nationUuid + ".stability-votes." + residentUuid, "UNDECIDED");
    }

    public Map<UUID, String> getAllCitizenVotes(UUID nationUuid) {
        Map<UUID, String> votes = new HashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".stability-votes");
        if (sec == null) return votes;
        for (String key : sec.getKeys(false)) {
            votes.put(UUID.fromString(key), sec.getString(key, "UNDECIDED"));
        }
        return votes;
    }

    public void clearStabilityVotes(UUID nationUuid) {
        data.set("nation." + nationUuid + ".stability-votes", null);
        saveData();
    }

    // --- National Laws ---
    public List<String> getActiveLawNames(UUID nationUuid) {
        return data.getStringList("nation." + nationUuid + ".active-laws");
    }

    public void setActiveLawNames(UUID nationUuid, List<String> laws) {
        data.set("nation." + nationUuid + ".active-laws", laws);
        saveData();
    }

    // --- Provinces ---
    public void saveProvince(UUID nationUuid, String provName, UUID governorUuid, List<String> townIds) {
        String base = "nation." + nationUuid + ".provinces." + provName;
        data.set(base + ".governor", governorUuid.toString());
        data.set(base + ".towns", townIds);
        data.set(base + ".gov-tax", 0.0);
        data.set(base + ".nation-override-tax", -1.0);
        data.set(base + ".last-tax", System.currentTimeMillis());
        saveData();
    }

    public boolean provinceExists(UUID nationUuid, String provName) {
        return data.contains("nation." + nationUuid + ".provinces." + provName);
    }

    public List<String> getProvinceNames(UUID nationUuid) {
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".provinces");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public UUID getProvinceGovernor(UUID nationUuid, String provName) {
        String raw = data.getString("nation." + nationUuid + ".provinces." + provName + ".governor");
        return raw != null ? UUID.fromString(raw) : null;
    }

    public List<String> getProvinceTownIds(UUID nationUuid, String provName) {
        return data.getStringList("nation." + nationUuid + ".provinces." + provName + ".towns");
    }

    public void setProvinceTownIds(UUID nationUuid, String provName, List<String> townIds) {
        data.set("nation." + nationUuid + ".provinces." + provName + ".towns", townIds);
        saveData();
    }

    public String getTownProvince(UUID nationUuid, UUID townUuid) {
        for (String prov : getProvinceNames(nationUuid)) {
            if (getProvinceTownIds(nationUuid, prov).contains(townUuid.toString())) return prov;
        }
        return null;
    }

    public double getProvinceGovTax(UUID nationUuid, String provName) {
        return data.getDouble("nation." + nationUuid + ".provinces." + provName + ".gov-tax", 0.0);
    }

    public void setProvinceGovTax(UUID nationUuid, String provName, double tax) {
        data.set("nation." + nationUuid + ".provinces." + provName + ".gov-tax", tax);
        saveData();
    }

    public double getProvinceNationOverrideTax(UUID nationUuid, String provName) {
        return data.getDouble("nation." + nationUuid + ".provinces." + provName + ".nation-override-tax", -1.0);
    }

    public void setProvinceNationOverrideTax(UUID nationUuid, String provName, double tax) {
        data.set("nation." + nationUuid + ".provinces." + provName + ".nation-override-tax", tax);
        saveData();
    }

    public long getProvinceLastTaxTime(UUID nationUuid, String provName) {
        return data.getLong("nation." + nationUuid + ".provinces." + provName + ".last-tax", System.currentTimeMillis());
    }

    public void setProvinceLastTaxTime(UUID nationUuid, String provName, long time) {
        data.set("nation." + nationUuid + ".provinces." + provName + ".last-tax", time);
        saveData();
    }

    // --- Binding Diplomatic Treaties ---
    public void saveTreaty(UUID nationA, UUID nationB, String type, long expiryTimestamp) {
        String key = nationA + "_" + nationB + "_" + type;
        data.set("treaties." + key + ".a", nationA.toString());
        data.set("treaties." + key + ".b", nationB.toString());
        data.set("treaties." + key + ".type", type);
        data.set("treaties." + key + ".expires", expiryTimestamp);
        saveData();
    }

    public boolean hasActiveTreaty(UUID nationA, UUID nationB, String type) {
        ConfigurationSection sec = data.getConfigurationSection("treaties");
        if (sec == null) return false;
        long now = System.currentTimeMillis();
        for (String key : sec.getKeys(false)) {
            String a = sec.getString(key + ".a");
            String b = sec.getString(key + ".b");
            String t = sec.getString(key + ".type");
            long exp = sec.getLong(key + ".expires", 0L);
            if (exp > now && type.equalsIgnoreCase(t)) {
                boolean matchForward = nationA.toString().equals(a) && nationB.toString().equals(b);
                boolean matchReverse = nationA.toString().equals(b) && nationB.toString().equals(a);
                if (matchForward || matchReverse) return true;
            }
        }
        return false;
    }

    public List<UUID> getTreatyPartners(UUID nationUuid, String type) {
        List<UUID> partners = new ArrayList<>();
        ConfigurationSection sec = data.getConfigurationSection("treaties");
        if (sec == null) return partners;
        long now = System.currentTimeMillis();
        for (String key : sec.getKeys(false)) {
            if (sec.getLong(key + ".expires", 0L) <= now) continue;
            if (!type.equalsIgnoreCase(sec.getString(key + ".type"))) continue;
            String a = sec.getString(key + ".a");
            String b = sec.getString(key + ".b");
            if (nationUuid.toString().equals(a) && b != null) partners.add(UUID.fromString(b));
            else if (nationUuid.toString().equals(b) && a != null) partners.add(UUID.fromString(a));
        }
        return partners;
    }

    public void cleanupExpiredTreaties() {
        ConfigurationSection sec = data.getConfigurationSection("treaties");
        if (sec == null) return;
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (String key : new ArrayList<>(sec.getKeys(false))) {
            if (sec.getLong(key + ".expires", 0L) <= now) {
                data.set("treaties." + key, null);
                changed = true;
            }
        }
        if (changed) saveData();
    }

    public long getTreatyExpiry(UUID nationA, UUID nationB, String type) {
        ConfigurationSection sec = data.getConfigurationSection("treaties");
        if (sec == null) return 0L;
        long latestExpiry = 0L;
        for (String key : sec.getKeys(false)) {
            String a = sec.getString(key + ".a");
            String b = sec.getString(key + ".b");
            if (!type.equalsIgnoreCase(sec.getString(key + ".type"))) continue;
            boolean matches = (nationA.toString().equals(a) && nationB.toString().equals(b))
                    || (nationA.toString().equals(b) && nationB.toString().equals(a));
            if (matches) latestExpiry = Math.max(latestExpiry, sec.getLong(key + ".expires", 0L));
        }
        return latestExpiry;
    }

    public void removeTreaty(UUID nationA, UUID nationB, String type) {
        ConfigurationSection sec = data.getConfigurationSection("treaties");
        if (sec == null) return;
        boolean changed = false;
        for (String key : new ArrayList<>(sec.getKeys(false))) {
            String a = sec.getString(key + ".a");
            String b = sec.getString(key + ".b");
            if (!type.equalsIgnoreCase(sec.getString(key + ".type"))) continue;
            boolean matches = (nationA.toString().equals(a) && nationB.toString().equals(b))
                    || (nationA.toString().equals(b) && nationB.toString().equals(a));
            if (matches) {
                data.set("treaties." + key, null);
                changed = true;
            }
        }
        if (changed) saveData();
    }

    public double getTariffRate(UUID nationUuid) {
        return data.getDouble("nation." + nationUuid + ".tariff-rate",
                plugin.getConfig().getDouble("tariffs.default-rate", 0.0));
    }

    // --- Multi-Chunk 3D Sub-Plots ---
    public void saveSubPlot(UUID townUuid, String id, UUID ownerUuid, String world,
                            int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        String base = "town." + townUuid + ".subplots." + id;
        data.set(base + ".owner", ownerUuid.toString());
        data.set(base + ".world", world);
        data.set(base + ".minX", minX);
        data.set(base + ".minY", minY);
        data.set(base + ".minZ", minZ);
        data.set(base + ".maxX", maxX);
        data.set(base + ".maxY", maxY);
        data.set(base + ".maxZ", maxZ);
        data.set(base + ".price", 0.0);
        data.set(base + ".mode", "SALE");
        data.set(base + ".tenant", "");
        data.set(base + ".last-rent", 0L);
        data.set(base + ".rules", new ArrayList<String>());
        saveData();
    }

    public boolean subPlotExists(UUID townUuid, String id) {
        return data.contains("town." + townUuid + ".subplots." + id);
    }

    public List<String> getSubPlotIds(UUID townUuid) {
        ConfigurationSection sec = data.getConfigurationSection("town." + townUuid + ".subplots");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public UUID getSubPlotOwner(UUID townUuid, String id) {
        String raw = data.getString("town." + townUuid + ".subplots." + id + ".owner");
        return (raw != null && !raw.isEmpty()) ? UUID.fromString(raw) : null;
    }

    public UUID getSubPlotTenant(UUID townUuid, String id) {
        String raw = data.getString("town." + townUuid + ".subplots." + id + ".tenant");
        return (raw != null && !raw.isEmpty()) ? UUID.fromString(raw) : null;
    }

    public void setSubPlotTenant(UUID townUuid, String id, UUID tenantUuid) {
        data.set("town." + townUuid + ".subplots." + id + ".tenant", tenantUuid == null ? "" : tenantUuid.toString());
        data.set("town." + townUuid + ".subplots." + id + ".last-rent", tenantUuid == null ? 0L : System.currentTimeMillis());
        saveData();
    }

    public double getSubPlotPrice(UUID townUuid, String id) {
        return data.getDouble("town." + townUuid + ".subplots." + id + ".price", 0.0);
    }

    public void setSubPlotPrice(UUID townUuid, String id, double price) {
        data.set("town." + townUuid + ".subplots." + id + ".price", price);
        saveData();
    }

    public String getSubPlotMode(UUID townUuid, String id) {
        return data.getString("town." + townUuid + ".subplots." + id + ".mode", "SALE");
    }

    public void setSubPlotMode(UUID townUuid, String id, String mode) {
        data.set("town." + townUuid + ".subplots." + id + ".mode", mode);
        saveData();
    }

    public List<String> getSubPlotRules(UUID townUuid, String id) {
        return data.getStringList("town." + townUuid + ".subplots." + id + ".rules");
    }

    public void addSubPlotRule(UUID townUuid, String id, String rule) {
        List<String> list = new ArrayList<>(getSubPlotRules(townUuid, id));
        list.add(rule);
        data.set("town." + townUuid + ".subplots." + id + ".rules", list);
        saveData();
    }

    public long getSubPlotLastRent(UUID townUuid, String id) {
        return data.getLong("town." + townUuid + ".subplots." + id + ".last-rent", 0L);
    }

    public void setSubPlotLastRent(UUID townUuid, String id, long time) {
        data.set("town." + townUuid + ".subplots." + id + ".last-rent", time);
        saveData();
    }

    public int[] getSubPlotBounds(UUID townUuid, String id) {
        String base = "town." + townUuid + ".subplots." + id;
        return new int[]{
                data.getInt(base + ".minX"), data.getInt(base + ".minY"), data.getInt(base + ".minZ"),
                data.getInt(base + ".maxX"), data.getInt(base + ".maxY"), data.getInt(base + ".maxZ")
        };
    }

    public String getSubPlotAt(UUID townUuid, String world, int x, int y, int z) {
        for (String id : getSubPlotIds(townUuid)) {
            String base = "town." + townUuid + ".subplots." + id;
            if (!world.equals(data.getString(base + ".world"))) continue;
            if (x >= data.getInt(base + ".minX") && x <= data.getInt(base + ".maxX")
                    && y >= data.getInt(base + ".minY") && y <= data.getInt(base + ".maxY")
                    && z >= data.getInt(base + ".minZ") && z <= data.getInt(base + ".maxZ")) {
                return id;
            }
        }
        return null;
    }

    // --- World Chronicle ---
    public List<String> getChronicleEntries() {
        return data.getStringList("chronicle.entries");
    }

    public void addChronicleEntry(String formattedEntry, int maxEntries) {
        List<String> entries = new ArrayList<>(getChronicleEntries());
        entries.add(0, formattedEntry);
        while (entries.size() > maxEntries) entries.remove(entries.size() - 1);
        data.set("chronicle.entries", entries);
        saveData();
    }

    // --- World Congress (United Nations) ---
    public void setCongressBounds(String world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        data.set("congress.bounds.world", world);
        data.set("congress.bounds.minX", minX);
        data.set("congress.bounds.minY", minY);
        data.set("congress.bounds.minZ", minZ);
        data.set("congress.bounds.maxX", maxX);
        data.set("congress.bounds.maxY", maxY);
        data.set("congress.bounds.maxZ", maxZ);
        saveData();
    }

    public boolean hasCongressBounds() {
        return data.contains("congress.bounds.world");
    }

    public boolean isInsideCongressBounds(String world, int x, int y, int z) {
        if (!hasCongressBounds()) return false;
        if (!world.equals(data.getString("congress.bounds.world"))) return false;
        return x >= data.getInt("congress.bounds.minX") && x <= data.getInt("congress.bounds.maxX")
                && y >= data.getInt("congress.bounds.minY") && y <= data.getInt("congress.bounds.maxY")
                && z >= data.getInt("congress.bounds.minZ") && z <= data.getInt("congress.bounds.maxZ");
    }

    public void setCongressWarp(Location loc) {
        if (loc == null || loc.getWorld() == null) return;
        data.set("congress.warp.world", loc.getWorld().getName());
        data.set("congress.warp.x", loc.getX());
        data.set("congress.warp.y", loc.getY());
        data.set("congress.warp.z", loc.getZ());
        data.set("congress.warp.yaw", loc.getYaw());
        data.set("congress.warp.pitch", loc.getPitch());
        saveData();
    }

    public Location getCongressWarp() {
        String worldName = data.getString("congress.warp.world");
        if (worldName == null) return null;
        World w = Bukkit.getWorld(worldName);
        if (w == null) return null;
        return new Location(w,
                data.getDouble("congress.warp.x"),
                data.getDouble("congress.warp.y"),
                data.getDouble("congress.warp.z"),
                (float) data.getDouble("congress.warp.yaw"),
                (float) data.getDouble("congress.warp.pitch"));
    }

    public int getCongressIntervalDays() {
        return data.getInt("congress.interval-days", plugin.getConfig().getInt("congress.default-interval-days", 7));
    }

    public void setCongressIntervalDays(int days) {
        data.set("congress.interval-days", days);
        saveData();
    }

    public int getCongressVotingDurationMinutes() {
        return data.getInt("congress.voting-duration-minutes",
                plugin.getConfig().getInt("congress.default-voting-duration-minutes", 1440));
    }

    public void setCongressVotingDurationMinutes(int minutes) {
        data.set("congress.voting-duration-minutes", minutes);
        saveData();
    }

    public String getCongressScheduledEffect() {
        return data.getString("congress.scheduled-effect", "");
    }

    public void setCongressScheduledEffect(String effect) {
        data.set("congress.scheduled-effect", effect);
        saveData();
    }

    public String getCongressProposedResolution() {
        return data.getString("congress.proposed", "");
    }

    public String getCongressActiveResolution() {
        return data.getString("congress.active", "");
    }

    public long getCongressSessionStart() {
        return data.getLong("congress.session-start", 0L);
    }

    public long getCongressLastSession() {
        return data.getLong("congress.last-session", 0L);
    }

    public void setCongressLastSession(long time) {
        data.set("congress.last-session", time);
        saveData();
    }

    public void startCongressSession(String resolutionName) {
        data.set("congress.proposed", resolutionName);
        data.set("congress.session-start", System.currentTimeMillis());
        data.set("congress.votes", null);
        saveData();
    }

    public void concludeCongressSession(String activeResolutionName) {
        data.set("congress.proposed", "");
        data.set("congress.active", activeResolutionName);
        data.set("congress.last-session", System.currentTimeMillis());
        data.set("congress.votes", null);
        saveData();
    }

    public void setCongressVote(UUID nationUuid, boolean support) {
        data.set("congress.votes." + nationUuid, support);
        saveData();
    }

    public Map<UUID, Boolean> getCongressVotes() {
        Map<UUID, Boolean> map = new HashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("congress.votes");
        if (sec == null) return map;
        for (String key : sec.getKeys(false)) {
            map.put(UUID.fromString(key), sec.getBoolean(key));
        }
        return map;
    }

    public boolean wasAnnouncementSent(String id, long scheduledAt) {
        return data.getLong("announcements.sent." + id, 0L) == scheduledAt;
    }

    public void markAnnouncementSent(String id, long scheduledAt) {
        data.set("announcements.sent." + id, scheduledAt);
        saveData();
    }

    // --- Sub-Ideology switching ---
    public long getLastSubIdeologySwitch(UUID nationUuid) {
        return data.getLong("nation." + nationUuid + ".sub-ideology-last-switch", 0L);
    }

    public void setLastSubIdeologySwitch(UUID nationUuid, long time) {
        data.set("nation." + nationUuid + ".sub-ideology-last-switch", time);
        saveData();
    }

    public double getSubIdeologySwitchCost(UUID nationUuid) {
        return data.getDouble("nation." + nationUuid + ".sub-ideology-switch-cost", 0.0);
    }

    public void setSubIdeologySwitchCost(UUID nationUuid, double cost) {
        data.set("nation." + nationUuid + ".sub-ideology-switch-cost", cost);
        saveData();
    }

    public String getPendingSubIdeologySwitch(UUID nationUuid) {
        return data.getString("nation." + nationUuid + ".sub-ideology-pending", null);
    }

    public void setPendingSubIdeologySwitch(UUID nationUuid, String subName) {
        data.set("nation." + nationUuid + ".sub-ideology-pending", subName);
        saveData();
    }

    public void clearPendingSubIdeologySwitch(UUID nationUuid) {
        data.set("nation." + nationUuid + ".sub-ideology-pending", null);
        saveData();
    }

    // --- Province roles ---
    public void setProvinceRole(UUID nationUuid, String provinceName, String role, UUID residentUuid) {
        data.set("nation." + nationUuid + ".provinces." + provinceName + ".roles." + role,
                residentUuid == null ? null : residentUuid.toString());
        saveData();
    }

    public UUID getProvinceRole(UUID nationUuid, String provinceName, String role) {
        String raw = data.getString("nation." + nationUuid + ".provinces." + provinceName + ".roles." + role);
        try {
            return raw == null ? null : UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public Map<String, UUID> getProvinceRoles(UUID nationUuid, String provinceName) {
        Map<String, UUID> result = new LinkedHashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".provinces." + provinceName + ".roles");
        if (sec == null) return result;
        for (String role : sec.getKeys(false)) {
            UUID member = getProvinceRole(nationUuid, provinceName, role);
            if (member != null) result.put(role, member);
        }
        return result;
    }

    // --- Province treasury ---
    public double getProvinceTreasury(UUID nationUuid, String provinceName) {
        return data.getDouble("nation." + nationUuid + ".provinces." + provinceName + ".treasury", 0.0);
    }

    public void setProvinceTreasury(UUID nationUuid, String provinceName, double amount) {
        data.set("nation." + nationUuid + ".provinces." + provinceName + ".treasury", Math.max(0.0, amount));
        saveData();
    }

    public void depositProvinceTreasury(UUID nationUuid, String provinceName, double amount) {
        data.set("nation." + nationUuid + ".provinces." + provinceName + ".treasury",
                Math.max(0.0, getProvinceTreasury(nationUuid, provinceName) + amount));
        saveData();
    }

    public boolean withdrawProvinceTreasury(UUID nationUuid, String provinceName, double amount) {
        double current = getProvinceTreasury(nationUuid, provinceName);
        if (current < amount) return false;
        setProvinceTreasury(nationUuid, provinceName, current - amount);
        return true;
    }

    // --- Province projects ---
    public void saveProvinceProject(UUID nationUuid, String provinceName, String projectId, String title,
                                    String description, double cost, UUID proposerUuid, String status) {
        String base = "nation." + nationUuid + ".provinces." + provinceName + ".projects." + projectId;
        data.set(base + ".title", title);
        data.set(base + ".description", description);
        data.set(base + ".cost", cost);
        data.set(base + ".proposer", proposerUuid.toString());
        data.set(base + ".status", status);
        data.set(base + ".created", System.currentTimeMillis());
        saveData();
    }

    public boolean provinceProjectExists(UUID nationUuid, String provinceName, String projectId) {
        return data.contains("nation." + nationUuid + ".provinces." + provinceName + ".projects." + projectId);
    }

    public List<String> getProvinceProjectIds(UUID nationUuid, String provinceName) {
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".provinces." + provinceName + ".projects");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public String getProvinceProject(UUID nationUuid, String provinceName, String projectId, String field) {
        return data.getString("nation." + nationUuid + ".provinces." + provinceName + ".projects." + projectId + "." + field);
    }

    public void setProvinceProject(UUID nationUuid, String provinceName, String projectId, String field, Object value) {
        data.set("nation." + nationUuid + ".provinces." + provinceName + ".projects." + projectId + "." + field, value);
        saveData();
    }

    public void deleteProvinceProject(UUID nationUuid, String provinceName, String projectId) {
        data.set("nation." + nationUuid + ".provinces." + provinceName + ".projects." + projectId, null);
        saveData();
    }

    // --- Province specialization ---
    public String getProvinceSpecialization(UUID nationUuid, String provinceName) {
        return data.getString("nation." + nationUuid + ".provinces." + provinceName + ".specialization", "NONE");
    }

    public void setProvinceSpecialization(UUID nationUuid, String provinceName, String specialization) {
        data.set("nation." + nationUuid + ".provinces." + provinceName + ".specialization", specialization);
        saveData();
    }

    public long getProvinceSpecializationLastChanged(UUID nationUuid, String provinceName) {
        return data.getLong("nation." + nationUuid + ".provinces." + provinceName + ".specialization-changed", 0L);
    }

    public void setProvinceSpecializationLastChanged(UUID nationUuid, String provinceName, long time) {
        data.set("nation." + nationUuid + ".provinces." + provinceName + ".specialization-changed", time);
        saveData();
    }

    // --- Town migration between provinces ---
    public String getTownPendingProvinceMove(UUID townUuid) {
        return data.getString("town." + townUuid + ".pending-province-move", null);
    }

    public void setTownPendingProvinceMove(UUID townUuid, String provinceName) {
        data.set("town." + townUuid + ".pending-province-move", provinceName);
        saveData();
    }

    public void clearTownPendingProvinceMove(UUID townUuid) {
        data.set("town." + townUuid + ".pending-province-move", null);
        saveData();
    }

    // --- Province secession ---
    public boolean isProvinceSeceding(UUID nationUuid, String provinceName) {
        return data.getBoolean("nation." + nationUuid + ".provinces." + provinceName + ".seceding", false);
    }

    public void setProvinceSeceding(UUID nationUuid, String provinceName, boolean seceding) {
        data.set("nation." + nationUuid + ".provinces." + provinceName + ".seceding", seceding);
        saveData();
    }

    public long getProvinceSecessionStart(UUID nationUuid, String provinceName) {
        return data.getLong("nation." + nationUuid + ".provinces." + provinceName + ".secession-start", 0L);
    }

    public void setProvinceSecessionStart(UUID nationUuid, String provinceName, long time) {
        data.set("nation." + nationUuid + ".provinces." + provinceName + ".secession-start", time);
        saveData();
    }

    // --- Referendums ---
    public void startReferendum(UUID nationUuid, String referendumId, String question, String type,
                                UUID proposerUuid, long endTime, double passThreshold) {
        String base = "nation." + nationUuid + ".referendums." + referendumId;
        data.set(base + ".question", question);
        data.set(base + ".type", type);
        data.set(base + ".proposer", proposerUuid.toString());
        data.set(base + ".end-time", endTime);
        data.set(base + ".pass-threshold", passThreshold);
        data.set(base + ".status", "ACTIVE");
        data.set(base + ".votes", null);
        saveData();
    }

    public boolean referendumExists(UUID nationUuid, String referendumId) {
        return data.contains("nation." + nationUuid + ".referendums." + referendumId);
    }

    public List<String> getReferendumIds(UUID nationUuid) {
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".referendums");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public String getReferendum(UUID nationUuid, String referendumId, String field) {
        return data.getString("nation." + nationUuid + ".referendums." + referendumId + "." + field);
    }

    public void setReferendum(UUID nationUuid, String referendumId, String field, Object value) {
        data.set("nation." + nationUuid + ".referendums." + referendumId + "." + field, value);
        saveData();
    }

    public void castReferendumVote(UUID nationUuid, String referendumId, UUID voterUuid, boolean support) {
        data.set("nation." + nationUuid + ".referendums." + referendumId + ".votes." + voterUuid, support);
        saveData();
    }

    public Map<UUID, Boolean> getReferendumVotes(UUID nationUuid, String referendumId) {
        Map<UUID, Boolean> votes = new LinkedHashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".referendums." + referendumId + ".votes");
        if (sec == null) return votes;
        for (String key : sec.getKeys(false)) {
            try {
                votes.put(UUID.fromString(key), sec.getBoolean(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return votes;
    }

    public void concludeReferendum(UUID nationUuid, String referendumId, boolean passed) {
        data.set("nation." + nationUuid + ".referendums." + referendumId + ".status", passed ? "PASSED" : "FAILED");
        saveData();
    }

    // --- Recalls ---
    public void startRecall(UUID nationUuid, String recallId, UUID targetUuid, String targetRole,
                            long endTime, double passThreshold) {
        String base = "nation." + nationUuid + ".recalls." + recallId;
        data.set(base + ".target", targetUuid.toString());
        data.set(base + ".target-role", targetRole);
        data.set(base + ".end-time", endTime);
        data.set(base + ".pass-threshold", passThreshold);
        data.set(base + ".status", "ACTIVE");
        data.set(base + ".votes", null);
        saveData();
    }

    public boolean recallExists(UUID nationUuid, String recallId) {
        return data.contains("nation." + nationUuid + ".recalls." + recallId);
    }

    public List<String> getRecallIds(UUID nationUuid) {
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".recalls");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public String getRecall(UUID nationUuid, String recallId, String field) {
        return data.getString("nation." + nationUuid + ".recalls." + recallId + "." + field);
    }

    public void setRecall(UUID nationUuid, String recallId, String field, Object value) {
        data.set("nation." + nationUuid + ".recalls." + recallId + "." + field, value);
        saveData();
    }

    public void castRecallVote(UUID nationUuid, String recallId, UUID voterUuid, boolean support) {
        data.set("nation." + nationUuid + ".recalls." + recallId + ".votes." + voterUuid, support);
        saveData();
    }

    public Map<UUID, Boolean> getRecallVotes(UUID nationUuid, String recallId) {
        Map<UUID, Boolean> votes = new LinkedHashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("nation." + nationUuid + ".recalls." + recallId + ".votes");
        if (sec == null) return votes;
        for (String key : sec.getKeys(false)) {
            try {
                votes.put(UUID.fromString(key), sec.getBoolean(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return votes;
    }

    public void concludeRecall(UUID nationUuid, String recallId, boolean passed) {
        data.set("nation." + nationUuid + ".recalls." + recallId + ".status", passed ? "PASSED" : "FAILED");
        saveData();
    }

    // --- Trade routes ---
    public void saveTradeRoute(UUID nationA, UUID nationB, String routeId, double volume, long lastTick) {
        String key = nationA + "_" + nationB;
        String base = "trade-routes." + key + "." + routeId;
        data.set(base + ".a", nationA.toString());
        data.set(base + ".b", nationB.toString());
        data.set(base + ".volume", volume);
        data.set(base + ".last-tick", lastTick);
        saveData();
    }

    public List<String> getTradeRouteIds(UUID nationUuid) {
        List<String> result = new ArrayList<>();
        ConfigurationSection sec = data.getConfigurationSection("trade-routes");
        if (sec == null) return result;
        for (String key : sec.getKeys(false)) {
            for (String routeId : sec.getConfigurationSection(key).getKeys(false)) {
                String a = sec.getConfigurationSection(key).getString(routeId + ".a");
                String b = sec.getConfigurationSection(key).getString(routeId + ".b");
                if (nationUuid.toString().equals(a) || nationUuid.toString().equals(b)) {
                    result.add(key + ":" + routeId);
                }
            }
        }
        return result;
    }

    public double getTradeRouteVolume(UUID nationA, UUID nationB, String routeId) {
        return data.getDouble("trade-routes." + nationA + "_" + nationB + "." + routeId + ".volume", 0.0);
    }

    public void setTradeRouteVolume(UUID nationA, UUID nationB, String routeId, double volume) {
        data.set("trade-routes." + nationA + "_" + nationB + "." + routeId + ".volume", volume);
        saveData();
    }

    public long getTradeRouteLastTick(UUID nationA, UUID nationB, String routeId) {
        return data.getLong("trade-routes." + nationA + "_" + nationB + "." + routeId + ".last-tick", 0L);
    }

    public void setTradeRouteLastTick(UUID nationA, UUID nationB, String routeId, long time) {
        data.set("trade-routes." + nationA + "_" + nationB + "." + routeId + ".last-tick", time);
        saveData();
    }

    public void removeTradeRoute(UUID nationA, UUID nationB, String routeId) {
        data.set("trade-routes." + nationA + "_" + nationB + "." + routeId, null);
        saveData();
    }

    // --- Conquest / occupation ---
    public boolean isTerritoryOccupied(UUID nationUuid) {
        return data.getBoolean("nation." + nationUuid + ".occupied", false);
    }

    public void setTerritoryOccupied(UUID nationUuid, boolean occupied) {
        data.set("nation." + nationUuid + ".occupied", occupied);
        saveData();
    }

    public UUID getOccupyingNation(UUID nationUuid) {
        String raw = data.getString("nation." + nationUuid + ".occupied-by");
        try {
            return raw == null ? null : UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void setOccupyingNation(UUID nationUuid, UUID occupierUuid) {
        data.set("nation." + nationUuid + ".occupied-by", occupierUuid == null ? null : occupierUuid.toString());
        saveData();
    }

    public long getOccupationStart(UUID nationUuid) {
        return data.getLong("nation." + nationUuid + ".occupation-start", 0L);
    }

    public void setOccupationStart(UUID nationUuid, long time) {
        data.set("nation." + nationUuid + ".occupation-start", time);
        saveData();
    }

    public double getOccupationTax(UUID nationUuid) {
        return data.getDouble("nation." + nationUuid + ".occupation-tax", 0.0);
    }

    public void setOccupationTax(UUID nationUuid, double tax) {
        data.set("nation." + nationUuid + ".occupation-tax", tax);
        saveData();
    }

    // --- Martial law / emergency powers ---
    public boolean isMartialLawActive(UUID nationUuid) {
        return data.getBoolean("nation." + nationUuid + ".martial-law", false);
    }

    public void setMartialLawActive(UUID nationUuid, boolean active) {
        data.set("nation." + nationUuid + ".martial-law", active);
        saveData();
    }

    public long getMartialLawStart(UUID nationUuid) {
        return data.getLong("nation." + nationUuid + ".martial-law-start", 0L);
    }

    public void setMartialLawStart(UUID nationUuid, long time) {
        data.set("nation." + nationUuid + ".martial-law-start", time);
        saveData();
    }

    public UUID getMartialLawDeclaredBy(UUID nationUuid) {
        String raw = data.getString("nation." + nationUuid + ".martial-law-declared-by");
        try {
            return raw == null ? null : UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void setMartialLawDeclaredBy(UUID nationUuid, UUID residentUuid) {
        data.set("nation." + nationUuid + ".martial-law-declared-by", residentUuid == null ? null : residentUuid.toString());
        saveData();
    }

    public long getMartialLawExpiresAt(UUID nationUuid) {
        return data.getLong("nation." + nationUuid + ".martial-law-expires", 0L);
    }

    public void setMartialLawExpiresAt(UUID nationUuid, long time) {
        data.set("nation." + nationUuid + ".martial-law-expires", time);
        saveData();
    }

    // --- Plot zones (townblock layer) ---
    public String getPlotZone(UUID townUuid, String plotId) {
        return data.getString("town." + townUuid + ".plots." + plotId + ".zone", "RESIDENTIAL");
    }

    public void setPlotZone(UUID townUuid, String plotId, String zone) {
        data.set("town." + townUuid + ".plots." + plotId + ".zone", zone);
        saveData();
    }

    public boolean isPlotForSale(UUID townUuid, String plotId) {
        return data.getBoolean("town." + townUuid + ".plots." + plotId + ".for-sale", false);
    }

    public void setPlotForSale(UUID townUuid, String plotId, boolean forSale) {
        data.set("town." + townUuid + ".plots." + plotId + ".for-sale", forSale);
        saveData();
    }

    public double getPlotSalePrice(UUID townUuid, String plotId) {
        return data.getDouble("town." + townUuid + ".plots." + plotId + ".sale-price", 0.0);
    }

    public void setPlotSalePrice(UUID townUuid, String plotId, double price) {
        data.set("town." + townUuid + ".plots." + plotId + ".sale-price", Math.max(0.0, price));
        saveData();
    }

    public UUID getPlotRentedTo(UUID townUuid, String plotId) {
        String raw = data.getString("town." + townUuid + ".plots." + plotId + ".rented-to");
        try {
            return raw == null ? null : UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void setPlotRentedTo(UUID townUuid, String plotId, UUID residentUuid) {
        data.set("town." + townUuid + ".plots." + plotId + ".rented-to", residentUuid == null ? null : residentUuid.toString());
        saveData();
    }

    public double getPlotRentPrice(UUID townUuid, String plotId) {
        return data.getDouble("town." + townUuid + ".plots." + plotId + ".rent-price", 0.0);
    }

    public void setPlotRentPrice(UUID townUuid, String plotId, double price) {
        data.set("town." + townUuid + ".plots." + plotId + ".rent-price", Math.max(0.0, price));
        saveData();
    }

    public long getPlotRentUntil(UUID townUuid, String plotId) {
        return data.getLong("town." + townUuid + ".plots." + plotId + ".rent-until", 0L);
    }

    public void setPlotRentUntil(UUID townUuid, String plotId, long time) {
        data.set("town." + townUuid + ".plots." + plotId + ".rent-until", time);
        saveData();
    }

    public List<String> getPlotImprovements(UUID townUuid, String plotId) {
        return data.getStringList("town." + townUuid + ".plots." + plotId + ".improvements");
    }

    public void setPlotImprovements(UUID townUuid, String plotId, List<String> improvements) {
        data.set("town." + townUuid + ".plots." + plotId + ".improvements", improvements);
        saveData();
    }

    public void addPlotImprovement(UUID townUuid, String plotId, String improvement) {
        List<String> current = getPlotImprovements(townUuid, plotId);
        if (!current.contains(improvement)) {
            current.add(improvement);
            setPlotImprovements(townUuid, plotId, current);
        }
    }

    public long getPlotAbandonedSince(UUID townUuid, String plotId) {
        return data.getLong("town." + townUuid + ".plots." + plotId + ".abandoned-since", 0L);
    }

    public void setPlotAbandonedSince(UUID townUuid, String plotId, long time) {
        data.set("town." + townUuid + ".plots." + plotId + ".abandoned-since", time);
        saveData();
    }

    public void addPlotAuditEntry(UUID townUuid, String plotId, String entry) {
        List<String> log = new ArrayList<>(data.getStringList("town." + townUuid + ".plots." + plotId + ".audit-log"));
        log.add(0, "[" + System.currentTimeMillis() + "] " + entry);
        while (log.size() > 50) log.remove(log.size() - 1);
        data.set("town." + townUuid + ".plots." + plotId + ".audit-log", log);
        saveData();
    }

    public List<String> getPlotAuditLog(UUID townUuid, String plotId) {
        return data.getStringList("town." + townUuid + ".plots." + plotId + ".audit-log");
    }

    // --- Town council roles ---
    public void setTownCouncilRole(UUID townUuid, String role, UUID residentUuid) {
        data.set("town." + townUuid + ".council." + role, residentUuid == null ? null : residentUuid.toString());
        saveData();
    }

    public UUID getTownCouncilRole(UUID townUuid, String role) {
        String raw = data.getString("town." + townUuid + ".council." + role);
        try {
            return raw == null ? null : UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public Map<String, UUID> getTownCouncil(UUID townUuid) {
        Map<String, UUID> result = new LinkedHashMap<>();
        ConfigurationSection sec = data.getConfigurationSection("town." + townUuid + ".council");
        if (sec == null) return result;
        for (String role : sec.getKeys(false)) {
            UUID member = getTownCouncilRole(townUuid, role);
            if (member != null) result.put(role, member);
        }
        return result;
    }

    // --- Town budget ---
    public double getTownBudgetAllocated(UUID townUuid, String category) {
        return data.getDouble("town." + townUuid + ".budget." + category + ".allocated", 0.0);
    }

    public void setTownBudgetAllocated(UUID townUuid, String category, double amount) {
        data.set("town." + townUuid + ".budget." + category + ".allocated", Math.max(0.0, amount));
        saveData();
    }

    public double getTownBudgetSpent(UUID townUuid, String category) {
        return data.getDouble("town." + townUuid + ".budget." + category + ".spent", 0.0);
    }

    public void setTownBudgetSpent(UUID townUuid, String category, double amount) {
        data.set("town." + townUuid + ".budget." + category + ".spent", Math.max(0.0, amount));
        saveData();
    }

    public void addTownBudgetSpent(UUID townUuid, String category, double amount) {
        setTownBudgetSpent(townUuid, category, getTownBudgetSpent(townUuid, category) + amount);
    }

    // --- War score ---
    public double getWarScore(UUID nationUuid) {
        return data.getDouble("nation." + nationUuid + ".war.score", 0.0);
    }

    public void setWarScore(UUID nationUuid, double score) {
        data.set("nation." + nationUuid + ".war.score", score);
        saveData();
    }

    public void addWarScore(UUID nationUuid, double delta) {
        setWarScore(nationUuid, getWarScore(nationUuid) + delta);
    }

    public List<String> getWarEnemies(UUID nationUuid) {
        return data.getStringList("nation." + nationUuid + ".war.enemies");
    }

    public void setWarEnemies(UUID nationUuid, List<String> enemies) {
        data.set("nation." + nationUuid + ".war.enemies", enemies);
        saveData();
    }

    public long getWarDeclaredAt(UUID nationUuid) {
        return data.getLong("nation." + nationUuid + ".war.declared-at", 0L);
    }

    public void setWarDeclaredAt(UUID nationUuid, long time) {
        data.set("nation." + nationUuid + ".war.declared-at", time);
        saveData();
    }

    // --- Server Seasons ---
    public String getCurrentSeason() {
        return data.getString("server.season", "SPRING");
    }

    public void setCurrentSeason(String season) {
        data.set("server.season", season);
        saveData();
    }

    public long getSeasonStartTime() {
        return data.getLong("server.season-start", System.currentTimeMillis());
    }

    public void setSeasonStartTime(long time) {
        data.set("server.season-start", time);
        saveData();
    }

    // --- Global Events ---
    public String getActiveGlobalEvent() {
        return data.getString("server.global-event", "NONE");
    }

    public void setActiveGlobalEvent(String event) {
        data.set("server.global-event", event);
        saveData();
    }

    public long getGlobalEventStartTime() {
        return data.getLong("server.global-event-start", 0L);
    }

    public void setGlobalEventStartTime(long time) {
        data.set("server.global-event-start", time);
        saveData();
    }

    public long getGlobalEventDurationMs() {
        return data.getLong("server.global-event-duration-ms", 0L);
    }

    public void setGlobalEventDurationMs(long ms) {
        data.set("server.global-event-duration-ms", ms);
        saveData();
    }

    // --- World Wonders ---
    public void saveWorldWonder(String wonderId, String name, double targetContribution,
                                double currentContribution, String status, String builderNation) {
        String base = "server.wonders." + wonderId;
        data.set(base + ".name", name);
        data.set(base + ".target-contribution", targetContribution);
        data.set(base + ".current-contribution", currentContribution);
        data.set(base + ".status", status);
        data.set(base + ".builder-nation", builderNation);
        data.set(base + ".completed-at", null);
        saveData();
    }

    public boolean worldWonderExists(String wonderId) {
        return data.contains("server.wonders." + wonderId);
    }

    public List<String> getWorldWonderIds() {
        ConfigurationSection sec = data.getConfigurationSection("server.wonders");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public String getWorldWonder(String wonderId, String field) {
        return data.getString("server.wonders." + wonderId + "." + field);
    }

    public void setWorldWonder(String wonderId, String field, Object value) {
        data.set("server.wonders." + wonderId + "." + field, value);
        saveData();
    }

    public double getWorldWonderContribution(String wonderId, UUID nationUuid) {
        return data.getDouble("server.wonders." + wonderId + ".contributions." + nationUuid, 0.0);
    }

    public void addWorldWonderContribution(String wonderId, UUID nationUuid, double amount) {
        String base = "server.wonders." + wonderId + ".contributions." + nationUuid;
        data.set(base, Math.max(0.0, getWorldWonderContribution(wonderId, nationUuid) + amount));
        saveData();
    }

    public List<String> getWorldWonderContributors(String wonderId) {
        ConfigurationSection sec = data.getConfigurationSection("server.wonders." + wonderId + ".contributions");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    // --- Embassies ---
    public void saveEmbassy(String embassyId, String hostNationUuid, String guestNationUuid,
                            String name, String status, long establishedAt) {
        String base = "server.embassies." + embassyId;
        data.set(base + ".host-nation", hostNationUuid);
        data.set(base + ".guest-nation", guestNationUuid);
        data.set(base + ".name", name);
        data.set(base + ".status", status);
        data.set(base + ".established-at", establishedAt);
        saveData();
    }

    public boolean embassyExists(String embassyId) {
        return data.contains("server.embassies." + embassyId);
    }

    public List<String> getEmbassyIds() {
        ConfigurationSection sec = data.getConfigurationSection("server.embassies");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public String getEmbassy(String embassyId, String field) {
        return data.getString("server.embassies." + embassyId + "." + field);
    }

    public void setEmbassy(String embassyId, String field, Object value) {
        data.set("server.embassies." + embassyId + "." + field, value);
        saveData();
    }

    public List<String> getEmbassiesForNation(String nationUuid) {
        List<String> result = new ArrayList<>();
        for (String id : getEmbassyIds()) {
            String host = getEmbassy(id, "host-nation");
            String guest = getEmbassy(id, "guest-nation");
            if (nationUuid.equals(host) || nationUuid.equals(guest)) {
                result.add(id);
            }
        }
        return result;
    }

    // --- Spies ---
    public void saveSpy(String spyId, String name, String nationUuid, String rank,
                        String status, int successCount, int failureCount) {
        String base = "server.spies." + spyId;
        data.set(base + ".name", name);
        data.set(base + ".nation", nationUuid);
        data.set(base + ".rank", rank);
        data.set(base + ".status", status);
        data.set(base + ".success-count", successCount);
        data.set(base + ".failure-count", failureCount);
        data.set(base + ".last-action", 0L);
        saveData();
    }

    public boolean spyExists(String spyId) {
        return data.contains("server.spies." + spyId);
    }

    public List<String> getSpyIds() {
        ConfigurationSection sec = data.getConfigurationSection("server.spies");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public List<String> getSpiesForNation(String nationUuid) {
        List<String> result = new ArrayList<>();
        for (String id : getSpyIds()) {
            if (nationUuid.equals(getSpy(id, "nation"))) {
                result.add(id);
            }
        }
        return result;
    }

    public String getSpy(String spyId, String field) {
        return data.getString("server.spies." + spyId + "." + field);
    }

    public void setSpy(String spyId, String field, Object value) {
        data.set("server.spies." + spyId + "." + field, value);
        saveData();
    }

    public int getSpyInt(String spyId, String field) {
        return data.getInt("server.spies." + spyId + "." + field, 0);
    }

    public void setSpyInt(String spyId, String field, int value) {
        data.set("server.spies." + spyId + "." + field, value);
        saveData();
    }

    public long getSpyLastAction(String spyId) {
        return data.getLong("server.spies." + spyId + ".last-action", 0L);
    }

    public void setSpyLastAction(String spyId, long time) {
        data.set("server.spies." + spyId + ".last-action", time);
        saveData();
    }

    // --- Market ---
    public void saveMarketListing(String listingId, String sellerUuid, String sellerName,
                                  String item, int amount, double price, long listedAt) {
        String base = "server.market." + listingId;
        data.set(base + ".seller-uuid", sellerUuid);
        data.set(base + ".seller-name", sellerName);
        data.set(base + ".item", item);
        data.set(base + ".amount", amount);
        data.set(base + ".price", price);
        data.set(base + ".listed-at", listedAt);
        data.set(base + ".sold", false);
        saveData();
    }

    public boolean marketListingExists(String listingId) {
        return data.contains("server.market." + listingId);
    }

    public List<String> getMarketListingIds() {
        ConfigurationSection sec = data.getConfigurationSection("server.market");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public String getMarketListing(String listingId, String field) {
        return data.getString("server.market." + listingId + "." + field);
    }

    public void setMarketListing(String listingId, String field, Object value) {
        data.set("server.market." + listingId + "." + field, value);
        saveData();
    }

    public int getMarketListingInt(String listingId, String field) {
        return data.getInt("server.market." + listingId + "." + field, 0);
    }

    public void setMarketListingInt(String listingId, String field, int value) {
        data.set("server.market." + listingId + "." + field, value);
        saveData();
    }

    public double getMarketListingDouble(String listingId, String field) {
        return data.getDouble("server.market." + listingId + "." + field, 0.0);
    }

    public void setMarketListingDouble(String listingId, String field, double value) {
        data.set("server.market." + listingId + "." + field, value);
        saveData();
    }

    public void removeMarketListing(String listingId) {
        data.set("server.market." + listingId, null);
        saveData();
    }

    // --- Infrastructure ---
    public void saveInfrastructure(String type, String infraId, String name, String builderUuid,
                                   String status, double cost) {
        String base = "server.infrastructure." + type + "." + infraId;
        data.set(base + ".name", name);
        data.set(base + ".builder", builderUuid);
        data.set(base + ".status", status);
        data.set(base + ".cost", cost);
        data.set(base + ".built-at", System.currentTimeMillis());
        saveData();
    }

    public boolean infrastructureExists(String type, String infraId) {
        return data.contains("server.infrastructure." + type + "." + infraId);
    }

    public List<String> getInfrastructureIds(String type) {
        ConfigurationSection sec = data.getConfigurationSection("server.infrastructure." + type);
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public String getInfrastructure(String type, String infraId, String field) {
        return data.getString("server.infrastructure." + type + "." + infraId + "." + field);
    }

    public void setInfrastructure(String type, String infraId, String field, Object value) {
        data.set("server.infrastructure." + type + "." + infraId + "." + field, value);
        saveData();
    }

    public double getInfrastructureDouble(String type, String infraId, String field) {
        return data.getDouble("server.infrastructure." + type + "." + infraId + "." + field, 0.0);
    }

    public void setInfrastructureDouble(String type, String infraId, String field, double value) {
        data.set("server.infrastructure." + type + "." + infraId + "." + field, value);
        saveData();
    }

    // --- Transport ---
    public void saveTransport(String type, String transportId, String name, String ownerUuid,
                              String status, double cost) {
        String base = "server.transport." + type + "." + transportId;
        data.set(base + ".name", name);
        data.set(base + ".owner", ownerUuid);
        data.set(base + ".status", status);
        data.set(base + ".cost", cost);
        data.set(base + ".built-at", System.currentTimeMillis());
        saveData();
    }

    public boolean transportExists(String type, String transportId) {
        return data.contains("server.transport." + type + "." + transportId);
    }

    public List<String> getTransportIds(String type) {
        ConfigurationSection sec = data.getConfigurationSection("server.transport." + type);
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public String getTransport(String type, String transportId, String field) {
        return data.getString("server.transport." + type + "." + transportId + "." + field);
    }

    public void setTransport(String type, String transportId, String field, Object value) {
        data.set("server.transport." + type + "." + transportId + "." + field, value);
        saveData();
    }

    public double getTransportDouble(String type, String transportId, String field) {
        return data.getDouble("server.transport." + type + "." + transportId + "." + field, 0.0);
    }

    public void setTransportDouble(String type, String transportId, String field, double value) {
        data.set("server.transport." + type + "." + transportId + "." + field, value);
        saveData();
    }

    // --- Generic long helpers ---
    public long getLong(String path, long defaultValue) {
        return data.getLong(path, defaultValue);
    }

    public void setLong(String path, long value) {
        data.set(path, value);
        saveData();
    }

    // --- National Capital Projects ---
    public void saveCapitalProject(String nationUuid, String projectId, String name,
                                   double targetContribution, double currentContribution,
                                   String status, String builder) {
        String base = "server.capital-projects." + nationUuid + "." + projectId;
        data.set(base + ".name", name);
        data.set(base + ".target-contribution", targetContribution);
        data.set(base + ".current-contribution", currentContribution);
        data.set(base + ".status", status);
        data.set(base + ".builder", builder);
        data.set(base + ".completed-at", null);
        saveData();
    }

    public boolean capitalProjectExists(String nationUuid, String projectId) {
        return data.contains("server.capital-projects." + nationUuid + "." + projectId);
    }

    public List<String> getCapitalProjectIds(String nationUuid) {
        ConfigurationSection sec = data.getConfigurationSection("server.capital-projects." + nationUuid);
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public String getCapitalProject(String nationUuid, String projectId, String field) {
        return data.getString("server.capital-projects." + nationUuid + "." + projectId + "." + field);
    }

    public void setCapitalProject(String nationUuid, String projectId, String field, Object value) {
        data.set("server.capital-projects." + nationUuid + "." + projectId + "." + field, value);
        saveData();
    }

    public double getCapitalProjectDouble(String nationUuid, String projectId, String field) {
        return data.getDouble("server.capital-projects." + nationUuid + "." + projectId + "." + field, 0.0);
    }

    public void setCapitalProjectDouble(String nationUuid, String projectId, String field, double value) {
        data.set("server.capital-projects." + nationUuid + "." + projectId + "." + field, value);
        saveData();
    }

    public double getCapitalProjectContribution(String nationUuid, String projectId, String contributorUuid) {
        return data.getDouble("server.capital-projects." + nationUuid + "." + projectId + ".contributions." + contributorUuid, 0.0);
    }

    public void addCapitalProjectContribution(String nationUuid, String projectId, String contributorUuid, double amount) {
        String base = "server.capital-projects." + nationUuid + "." + projectId + ".contributions." + contributorUuid;
        data.set(base, Math.max(0.0, getCapitalProjectContribution(nationUuid, projectId, contributorUuid) + amount));
        saveData();
    }

    public List<String> getCapitalProjectContributors(String nationUuid, String projectId) {
        ConfigurationSection sec = data.getConfigurationSection("server.capital-projects." + nationUuid + "." + projectId + ".contributions");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    // --- National Monuments ---
    public void saveNationalMonument(String monumentId, String nationUuid, String type,
                                     String location, long builtAt) {
        String base = "server.national-monuments." + monumentId;
        data.set(base + ".nation", nationUuid);
        data.set(base + ".type", type);
        data.set(base + ".location", location);
        data.set(base + ".built-at", builtAt);
        saveData();
    }

    public boolean nationalMonumentExists(String monumentId) {
        return data.contains("server.national-monuments." + monumentId);
    }

    public String getNationalMonument(String monumentId, String field) {
        return data.getString("server.national-monuments." + monumentId + "." + field);
    }

    public long getNationalMonumentLong(String monumentId, String field) {
        return data.getLong("server.national-monuments." + monumentId + "." + field, 0L);
    }

    public void removeNationalMonument(String monumentId) {
        data.set("server.national-monuments." + monumentId, null);
        saveData();
    }

    public List<String> getNationalMonumentsForNation(String nationUuid) {
        List<String> result = new ArrayList<>();
        ConfigurationSection sec = data.getConfigurationSection("server.national-monuments");
        if (sec == null) return result;
        for (String key : sec.getKeys(false)) {
            String nation = sec.getString(key + ".nation");
            if (nationUuid.equals(nation)) {
                result.add(key);
            }
        }
        return result;
    }

    // --- Alliances ---
    public void saveAlliance(String allianceId, String name, String founderUuid,
                             List<String> memberNations, String status, long createdAt) {
        String base = "server.alliances." + allianceId;
        data.set(base + ".name", name);
        data.set(base + ".founder", founderUuid);
        data.set(base + ".members", memberNations);
        data.set(base + ".status", status);
        data.set(base + ".created-at", createdAt);
        saveData();
    }

    public boolean allianceExists(String allianceId) {
        return data.contains("server.alliances." + allianceId);
    }

    public List<String> getAllianceIds() {
        ConfigurationSection sec = data.getConfigurationSection("server.alliances");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public List<String> getAlliancesForNation(String nationUuid) {
        List<String> result = new ArrayList<>();
        for (String id : getAllianceIds()) {
            List<String> members = getAllianceStringList(id, "members");
            if (members != null && members.contains(nationUuid)) {
                result.add(id);
            }
        }
        return result;
    }

    public String getAlliance(String allianceId, String field) {
        return data.getString("server.alliances." + allianceId + "." + field);
    }

    public void setAlliance(String allianceId, String field, Object value) {
        data.set("server.alliances." + allianceId + "." + field, value);
        saveData();
    }

    public List<String> getAllianceStringList(String allianceId, String field) {
        return data.getStringList("server.alliances." + allianceId + "." + field);
    }

    public void setAllianceStringList(String allianceId, String field, List<String> value) {
        data.set("server.alliances." + allianceId + "." + field, value);
        saveData();
    }

    public long getAllianceLong(String allianceId, String field) {
        return data.getLong("server.alliances." + allianceId + "." + field, 0L);
    }

    public void setAllianceLong(String allianceId, String field, long value) {
        data.set("server.alliances." + allianceId + "." + field, value);
        saveData();
    }

    // --- Federations ---
    public void saveFederation(String federationId, String name, String founderUuid,
                               List<String> memberNations, String status, long createdAt,
                               int legislatureSeats) {
        String base = "server.federations." + federationId;
        data.set(base + ".name", name);
        data.set(base + ".founder", founderUuid);
        data.set(base + ".members", memberNations);
        data.set(base + ".status", status);
        data.set(base + ".created-at", createdAt);
        data.set(base + ".legislature-seats", legislatureSeats);
        saveData();
    }

    public boolean federationExists(String federationId) {
        return data.contains("server.federations." + federationId);
    }

    public List<String> getFederationIds() {
        ConfigurationSection sec = data.getConfigurationSection("server.federations");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public List<String> getFederationsForNation(String nationUuid) {
        List<String> result = new ArrayList<>();
        for (String id : getFederationIds()) {
            List<String> members = getFederationStringList(id, "members");
            if (members != null && members.contains(nationUuid)) {
                result.add(id);
            }
        }
        return result;
    }

    public String getFederation(String federationId, String field) {
        return data.getString("server.federations." + federationId + "." + field);
    }

    public void setFederation(String federationId, String field, Object value) {
        data.set("server.federations." + federationId + "." + field, value);
        saveData();
    }

    public List<String> getFederationStringList(String federationId, String field) {
        return data.getStringList("server.federations." + federationId + "." + field);
    }

    public void setFederationStringList(String federationId, String field, List<String> value) {
        data.set("server.federations." + federationId + "." + field, value);
        saveData();
    }

    public int getFederationInt(String federationId, String field) {
        return data.getInt("server.federations." + federationId + "." + field, 0);
    }

    public void setFederationInt(String federationId, String field, int value) {
        data.set("server.federations." + federationId + "." + field, value);
        saveData();
    }

    public long getFederationLong(String federationId, String field) {
        return data.getLong("server.federations." + federationId + "." + field, 0L);
    }

    public void setFederationLong(String federationId, String field, long value) {
        data.set("server.federations." + federationId + "." + field, value);
        saveData();
    }

    // --- Conscription / Mobilization ---
    public void setConscription(String nationUuid, boolean active, int conscriptCount,
                                long startedAt, long expiresAt) {
        String base = "server.conscription." + nationUuid;
        data.set(base + ".active", active);
        data.set(base + ".conscript-count", conscriptCount);
        data.set(base + ".started-at", startedAt);
        data.set(base + ".expires-at", expiresAt);
        saveData();
    }

    public boolean isConscriptionActive(String nationUuid) {
        return data.getBoolean("server.conscription." + nationUuid + ".active", false);
    }

    public int getConscriptCount(String nationUuid) {
        return data.getInt("server.conscription." + nationUuid + ".conscript-count", 0);
    }

    public void setConscriptCount(String nationUuid, int count) {
        data.set("server.conscription." + nationUuid + ".conscript-count", count);
        saveData();
    }

    public long getConscriptionStartedAt(String nationUuid) {
        return data.getLong("server.conscription." + nationUuid + ".started-at", 0L);
    }

    public void setConscriptionStartedAt(String nationUuid, long time) {
        data.set("server.conscription." + nationUuid + ".started-at", time);
        saveData();
    }

    public long getConscriptionExpiresAt(String nationUuid) {
        return data.getLong("server.conscription." + nationUuid + ".expires-at", 0L);
    }

    public void setConscriptionExpiresAt(String nationUuid, long time) {
        data.set("server.conscription." + nationUuid + ".expires-at", time);
        saveData();
    }

    // --- Customs Tariffs ---
    public void setCustomsTariff(String nationUuid, String targetNationUuid, double rate) {
        String base = "server.customs." + nationUuid + "." + targetNationUuid;
        data.set(base + ".rate", rate);
        data.set(base + ".set-at", System.currentTimeMillis());
        saveData();
    }

    public double getCustomsTariff(String nationUuid, String targetNationUuid) {
        return data.getDouble("server.customs." + nationUuid + "." + targetNationUuid + ".rate", 0.0);
    }

    public void removeCustomsTariff(String nationUuid, String targetNationUuid) {
        data.set("server.customs." + nationUuid + "." + targetNationUuid, null);
        saveData();
    }

    public List<String> getCustomsTariffTargets(String nationUuid) {
        ConfigurationSection sec = data.getConfigurationSection("server.customs." + nationUuid);
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public void setGlobalCustomsTariff(String nationUuid, double rate) {
        data.set("server.customs." + nationUuid + ".global", rate);
        saveData();
    }

    public double getGlobalCustomsTariff(String nationUuid) {
        return data.getDouble("server.customs." + nationUuid + ".global", 0.0);
    }

    // --- Trade Blocs ---
    public void saveTradeBloc(String blocId, String name, String founderUuid,
                              List<String> memberNations, String status, long createdAt) {
        String base = "server.tradeblocs." + blocId;
        data.set(base + ".name", name);
        data.set(base + ".founder", founderUuid);
        data.set(base + ".members", memberNations);
        data.set(base + ".status", status);
        data.set(base + ".created-at", createdAt);
        saveData();
    }

    public boolean tradeBlocExists(String blocId) {
        return data.contains("server.tradeblocs." + blocId);
    }

    public List<String> getTradeBlocIds() {
        ConfigurationSection sec = data.getConfigurationSection("server.tradeblocs");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public List<String> getTradeBlocsForNation(String nationUuid) {
        List<String> result = new ArrayList<>();
        for (String id : getTradeBlocIds()) {
            List<String> members = getTradeBlocStringList(id, "members");
            if (members != null && members.contains(nationUuid)) {
                result.add(id);
            }
        }
        return result;
    }

    public String getTradeBloc(String blocId, String field) {
        return data.getString("server.tradeblocs." + blocId + "." + field);
    }

    public void setTradeBloc(String blocId, String field, Object value) {
        data.set("server.tradeblocs." + blocId + "." + field, value);
        saveData();
    }

    public List<String> getTradeBlocStringList(String blocId, String field) {
        return data.getStringList("server.tradeblocs." + blocId + "." + field);
    }

    public void setTradeBlocStringList(String blocId, String field, List<String> value) {
        data.set("server.tradeblocs." + blocId + "." + field, value);
        saveData();
    }

    public long getTradeBlocLong(String blocId, String field) {
        return data.getLong("server.tradeblocs." + blocId + "." + field, 0L);
    }

    public void setTradeBlocLong(String blocId, String field, long value) {
        data.set("server.tradeblocs." + blocId + "." + field, value);
        saveData();
    }

    // --- Propaganda Campaigns ---
    public void savePropaganda(String propagandaId, String nationUuid, String targetNationUuid,
                               String type, String status, long startedAt, long expiresAt) {
        String base = "server.propaganda." + propagandaId;
        data.set(base + ".nation", nationUuid);
        data.set(base + ".target-nation", targetNationUuid);
        data.set(base + ".type", type);
        data.set(base + ".status", status);
        data.set(base + ".started-at", startedAt);
        data.set(base + ".expires-at", expiresAt);
        saveData();
    }

    public boolean propagandaExists(String propagandaId) {
        return data.contains("server.propaganda." + propagandaId);
    }

    public List<String> getPropagandaIds() {
        ConfigurationSection sec = data.getConfigurationSection("server.propaganda");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public List<String> getPropagandaForNation(String nationUuid) {
        List<String> result = new ArrayList<>();
        for (String id : getPropagandaIds()) {
            String nation = data.getString("server.propaganda." + id + ".nation");
            if (nationUuid.equals(nation)) {
                result.add(id);
            }
        }
        return result;
    }

    public String getPropaganda(String propagandaId, String field) {
        return data.getString("server.propaganda." + propagandaId + "." + field);
    }

    public void setPropaganda(String propagandaId, String field, Object value) {
        data.set("server.propaganda." + propagandaId + "." + field, value);
        saveData();
    }

    public long getPropagandaLong(String propagandaId, String field) {
        return data.getLong("server.propaganda." + propagandaId + "." + field, 0L);
    }

    public void setPropagandaLong(String propagandaId, String field, long value) {
        data.set("server.propaganda." + propagandaId + "." + field, value);
        saveData();
    }

    // --- Political Scandals ---
    public void saveScandal(String scandalId, String nationUuid, String targetNationUuid,
                            String type, String status, long startedAt, long expiresAt,
                            double stabilityImpact) {
        String base = "server.scandals." + scandalId;
        data.set(base + ".nation", nationUuid);
        data.set(base + ".target-nation", targetNationUuid);
        data.set(base + ".type", type);
        data.set(base + ".status", status);
        data.set(base + ".started-at", startedAt);
        data.set(base + ".expires-at", expiresAt);
        data.set(base + ".stability-impact", stabilityImpact);
        saveData();
    }

    public boolean scandalExists(String scandalId) {
        return data.contains("server.scandals." + scandalId);
    }

    public List<String> getScandalIds() {
        ConfigurationSection sec = data.getConfigurationSection("server.scandals");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public List<String> getScandalsForNation(String nationUuid) {
        List<String> result = new ArrayList<>();
        for (String id : getScandalIds()) {
            String nation = data.getString("server.scandals." + id + ".nation");
            if (nationUuid.equals(nation)) {
                result.add(id);
            }
        }
        return result;
    }

    public String getScandal(String scandalId, String field) {
        return data.getString("server.scandals." + scandalId + "." + field);
    }

    public void setScandal(String scandalId, String field, Object value) {
        data.set("server.scandals." + scandalId + "." + field, value);
        saveData();
    }

    public double getScandalDouble(String scandalId, String field) {
        return data.getDouble("server.scandals." + scandalId + "." + field, 0.0);
    }

    public void setScandalDouble(String scandalId, String field, double value) {
        data.set("server.scandals." + scandalId + "." + field, value);
        saveData();
    }

    public long getScandalLong(String scandalId, String field) {
        return data.getLong("server.scandals." + scandalId + "." + field, 0L);
    }

    public void setScandalLong(String scandalId, String field, long value) {
        data.set("server.scandals." + scandalId + "." + field, value);
        saveData();
    }

    // --- Exile & Defection ---
    public void setExiled(String residentUuid, boolean exiled, String exilingNationUuid,
                          long exiledAt, long expiresAt) {
        String base = "server.exile." + residentUuid;
        data.set(base + ".exiled", exiled);
        data.set(base + ".exiling-nation", exilingNationUuid);
        data.set(base + ".exiled-at", exiledAt);
        data.set(base + ".expires-at", expiresAt);
        saveData();
    }

    public boolean isExiled(String residentUuid) {
        return data.getBoolean("server.exile." + residentUuid + ".exiled", false);
    }

    public String getExilingNation(String residentUuid) {
        return data.getString("server.exile." + residentUuid + ".exiling-nation");
    }

    public long getExiledAt(String residentUuid) {
        return data.getLong("server.exile." + residentUuid + ".exiled-at", 0L);
    }

    public long getExileExpiresAt(String residentUuid) {
        return data.getLong("server.exile." + residentUuid + ".expires-at", 0L);
    }

    public void setDefectionCooldown(String residentUuid, long cooldownUntil) {
        data.set("server.defection." + residentUuid + ".cooldown-until", cooldownUntil);
        saveData();
    }

    public long getDefectionCooldown(String residentUuid) {
        return data.getLong("server.defection." + residentUuid + ".cooldown-until", 0L);
    }

    // --- National Holidays ---
    public void saveHoliday(String holidayId, String nationUuid, String name,
                            String type, long startedAt, long expiresAt) {
        String base = "server.holidays." + holidayId;
        data.set(base + ".nation", nationUuid);
        data.set(base + ".name", name);
        data.set(base + ".type", type);
        data.set(base + ".started-at", startedAt);
        data.set(base + ".expires-at", expiresAt);
        saveData();
    }

    public boolean holidayExists(String holidayId) {
        return data.contains("server.holidays." + holidayId);
    }

    public List<String> getHolidayIds() {
        ConfigurationSection sec = data.getConfigurationSection("server.holidays");
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public List<String> getHolidaysForNation(String nationUuid) {
        List<String> result = new ArrayList<>();
        for (String id : getHolidayIds()) {
            String nation = data.getString("server.holidays." + id + ".nation");
            if (nationUuid.equals(nation)) {
                result.add(id);
            }
        }
        return result;
    }

    public String getHoliday(String holidayId, String field) {
        return data.getString("server.holidays." + holidayId + "." + field);
    }

    public void setHoliday(String holidayId, String field, Object value) {
        data.set("server.holidays." + holidayId + "." + field, value);
        saveData();
    }

    public long getHolidayLong(String holidayId, String field) {
        return data.getLong("server.holidays." + holidayId + "." + field, 0L);
    }

    public void setHolidayLong(String holidayId, String field, long value) {
        data.set("server.holidays." + holidayId + "." + field, value);
        saveData();
    }

    // --- Zoning Laws ---
    public void saveZoningLaw(String townUuid, String zoneType, String restriction,
                              String value, String setBy, long setAt) {
        String base = "server.zoning." + townUuid + "." + zoneType;
        data.set(base + ".restriction", restriction);
        data.set(base + ".value", value);
        data.set(base + ".set-by", setBy);
        data.set(base + ".set-at", setAt);
        saveData();
    }

    public boolean zoningLawExists(String townUuid, String zoneType) {
        return data.contains("server.zoning." + townUuid + "." + zoneType);
    }

    public List<String> getZoningLawZoneTypes(String townUuid) {
        ConfigurationSection sec = data.getConfigurationSection("server.zoning." + townUuid);
        return sec == null ? new ArrayList<>() : new ArrayList<>(sec.getKeys(false));
    }

    public String getZoningLaw(String townUuid, String zoneType, String field) {
        return data.getString("server.zoning." + townUuid + "." + zoneType + "." + field);
    }

    public void setZoningLaw(String townUuid, String zoneType, String field, Object value) {
        data.set("server.zoning." + townUuid + "." + zoneType + "." + field, value);
        saveData();
    }

    public void removeZoningLaw(String townUuid, String zoneType) {
        data.set("server.zoning." + townUuid + "." + zoneType, null);
        saveData();
    }

    // --- Nation Stability Modifiers (for events, monuments, etc.) ---
    public double getNationStabilityModifier(String nationUuid) {
        return data.getDouble("server.nation-stability-modifiers." + nationUuid, 0.0);
    }

    public void addNationStabilityModifier(String nationUuid, double amount) {
        double current = getNationStabilityModifier(nationUuid);
        data.set("server.nation-stability-modifiers." + nationUuid, current + amount);
        saveData();
    }

    public void setNationStabilityModifier(String nationUuid, double amount) {
        data.set("server.nation-stability-modifiers." + nationUuid, amount);
        saveData();
    }
}
