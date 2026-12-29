package com.citylogic.model.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.citylogic.model.core.Building;
import com.citylogic.model.core.Cell;
import com.citylogic.model.core.City;
import com.citylogic.model.core.CityGrid;
import com.citylogic.model.core.CityState;
import com.citylogic.model.core.TerrainType;
import com.citylogic.model.core.policies.PolicyType;
import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.Park;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.buildings.Shop;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.ZoneId;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

public class SaveManager {
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");
    private static final int TIMESTAMP_SUFFIX_LENGTH = 20;

    public static Path createSavePath(String name, Path savesDirectory, LocalDateTime timestamp) {
        Objects.requireNonNull(savesDirectory, "Saves directory cannot be null");
        Objects.requireNonNull(timestamp, "Timestamp cannot be null");

        String safeName = sanitizeName(name);
        return savesDirectory.resolve(
                safeName + "_" + TIMESTAMP_FORMAT.format(timestamp) + ".json");
    }

    public List<SaveEntry> listSaves(Path savesDirectory) throws IOException {
        Objects.requireNonNull(savesDirectory, "Saves directory cannot be null");
        if (Files.notExists(savesDirectory)) {
            return List.of();
        }
        if (!Files.isDirectory(savesDirectory)) {
            throw new IOException("Save path is not a directory: " + savesDirectory);
        }

        List<SaveEntry> saves = new ArrayList<>();
        try (Stream<Path> files = Files.list(savesDirectory)) {
            for (Path path : files.toList()) {
                String filename = path.getFileName().toString();
                if (!Files.isRegularFile(path)
                        || !filename.toLowerCase(Locale.ROOT).endsWith(".json")) {
                    continue;
                }

                String baseName = filename.substring(0, filename.length() - ".json".length());
                LocalDateTime modifiedAt = LocalDateTime.ofInstant(
                        Files.getLastModifiedTime(path).toInstant(), ZoneId.systemDefault());
                saves.add(parseSaveEntry(path, baseName, modifiedAt));
            }
        }

        saves.sort(Comparator.comparing(SaveEntry::timestamp).reversed()
                .thenComparing(SaveEntry::name));
        return List.copyOf(saves);
    }

    public City load(Path savePath) throws IOException {
        Objects.requireNonNull(savePath, "Save path cannot be null");
        if (!Files.isRegularFile(savePath)) {
            throw new IOException("Save file does not exist: " + savePath);
        }

        JsonNode root;
        try {
            root = JSON_MAPPER.readTree(savePath.toFile());
        } catch (JsonProcessingException e) {
            throw new IOException("Invalid save JSON: " + e.getOriginalMessage(), e);
        }
        if (root == null || !root.isObject()) {
            throw invalidSave("root must be a JSON object");
        }

        int schemaVersion = requiredInteger(root, "schemaVersion", "root");
        if (schemaVersion != 1) {
            throw invalidSave("unsupported schema version: " + schemaVersion);
        }

        JsonNode cityNode = requiredObject(root, "city", "root");
        String name = requiredText(cityNode, "name", "city");
        double budget = requiredNumber(cityNode, "budget", "city");
        int tick = requiredInteger(cityNode, "tick", "city");
        PolicyType policyType = readPolicyType(cityNode);

        JsonNode stateNode = requiredObject(cityNode, "state", "city");
        CityState state;
        try {
            state = new CityState(
                    requiredInteger(stateNode, "population", "city.state"),
                    requiredNumber(stateNode, "happiness", "city.state"),
                    requiredNumber(stateNode, "pollution", "city.state"),
                    requiredNumber(stateNode, "energy", "city.state"),
                    requiredNumber(stateNode, "income", "city.state"),
                    requiredNumber(stateNode, "powerSupply", "city.state"),
                    requiredNumber(stateNode, "powerDemand", "city.state"));
        } catch (IllegalArgumentException e) {
            throw invalidSave("invalid city state: " + e.getMessage(), e);
        }

        JsonNode gridNode = requiredObject(cityNode, "grid", "city");
        int width = requiredInteger(gridNode, "width", "city.grid");
        int height = requiredInteger(gridNode, "height", "city.grid");
        if (width != CityGrid.DEFAULT_WIDTH || height != CityGrid.DEFAULT_HEIGHT) {
            throw invalidSave("unsupported grid dimensions: " + width + "x" + height);
        }

        CityGrid grid = new CityGrid(width, height);
        JsonNode buildings = gridNode.get("buildings");
        if (buildings == null || !buildings.isArray()) {
            throw invalidSave("city.grid.buildings must be an array");
        }

        Set<String> buildingIds = new HashSet<>();
        for (JsonNode placement : buildings) {
            if (!placement.isObject()) {
                throw invalidSave("each building placement must be an object");
            }
            int x = requiredInteger(placement, "x", "building");
            int y = requiredInteger(placement, "y", "building");
            if (!grid.isInside(x, y)) {
                throw invalidSave("building coordinates are outside the grid: (" + x + ", " + y + ")");
            }

            Cell cell = grid.getCell(x, y);
            if (cell.isOccupied()) {
                throw invalidSave("multiple buildings occupy cell (" + x + ", " + y + ")");
            }
            try {
                cell.setTerrainType(TerrainType.valueOf(
                        requiredText(placement, "terrain", "building")));
            } catch (IllegalArgumentException e) {
                throw invalidSave("invalid terrain at (" + x + ", " + y + ")", e);
            }
            cell.setAccessible(requiredBoolean(placement, "accessible", "building"));

            JsonNode buildingNode = requiredObject(placement, "building", "building placement");
            Building building;
            try {
                building = readBuilding(buildingNode);
            } catch (IllegalArgumentException e) {
                throw invalidSave("invalid building at (" + x + ", " + y + "): "
                        + e.getMessage(), e);
            }
            if (!buildingIds.add(building.getId())) {
                throw invalidSave("duplicate building ID: " + building.getId());
            }
            cell.setBuilding(building);
        }

        try {
            return City.restore(name, budget, tick, grid, state, policyType);
        } catch (IllegalArgumentException e) {
            throw invalidSave("invalid city data: " + e.getMessage(), e);
        }
    }

    private static PolicyType readPolicyType(JsonNode cityNode) throws IOException {
        JsonNode value = cityNode.get("policy");
        if (value == null) {
            return PolicyType.NONE;
        }
        if (!value.isTextual()) {
            throw invalidSave("city.policy must be a string");
        }
        try {
            return PolicyType.valueOf(value.textValue());
        } catch (IllegalArgumentException e) {
            throw invalidSave("unsupported policy: " + value.textValue(), e);
        }
    }

    private static Building readBuilding(JsonNode node) throws IOException {
        String type = requiredText(node, "type", "building");
        String id = requiredText(node, "id", "building");
        int cost = requiredInteger(node, "cost", "building");
        double maintenance = requiredNumber(node, "maintenance", "building");
        double pollutionProduced = requiredNumber(node, "pollutionProduced", "building");

        return switch (type) {
            case "HOUSE" -> new House(
                    id, cost, maintenance, pollutionProduced,
                    requiredInteger(node, "capacity", "building"));
            case "FACTORY" -> new FactoryBuilding(
                    id, cost, maintenance, pollutionProduced,
                    requiredInteger(node, "workersNeeded", "building"),
                    requiredNumber(node, "production", "building"));
            case "PARK" -> new Park(
                    id, cost, maintenance, pollutionProduced,
                    requiredNumber(node, "pollutionReduction", "building"));
            case "POWER_PLANT" -> new PowerPlant(
                    id, cost, maintenance, pollutionProduced,
                    requiredNumber(node, "energyProduced", "building"),
                    requiredInteger(node, "energyRange", "building"));
            case "SHOP" -> new Shop(
                    id, cost, maintenance, pollutionProduced,
                    requiredNumber(node, "incomeBonus", "building"));
            case "ROAD" -> new Road(id, cost, maintenance, pollutionProduced);
            default -> throw new IllegalArgumentException("unsupported building type: " + type);
        };
    }

    private static JsonNode requiredObject(JsonNode parent, String field, String parentPath)
            throws IOException {
        JsonNode value = parent.get(field);
        if (value == null || !value.isObject()) {
            throw invalidSave(parentPath + "." + field + " must be an object");
        }
        return value;
    }

    private static String requiredText(JsonNode parent, String field, String parentPath)
            throws IOException {
        JsonNode value = parent.get(field);
        if (value == null || !value.isTextual() || value.textValue().isBlank()) {
            throw invalidSave(parentPath + "." + field + " must be a non-empty string");
        }
        return value.textValue();
    }

    private static int requiredInteger(JsonNode parent, String field, String parentPath)
            throws IOException {
        JsonNode value = parent.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
            throw invalidSave(parentPath + "." + field + " must be an integer");
        }
        return value.intValue();
    }

    private static double requiredNumber(JsonNode parent, String field, String parentPath)
            throws IOException {
        JsonNode value = parent.get(field);
        if (value == null || !value.isNumber() || !Double.isFinite(value.doubleValue())) {
            throw invalidSave(parentPath + "." + field + " must be a finite number");
        }
        return value.doubleValue();
    }

    private static boolean requiredBoolean(JsonNode parent, String field, String parentPath)
            throws IOException {
        JsonNode value = parent.get(field);
        if (value == null || !value.isBoolean()) {
            throw invalidSave(parentPath + "." + field + " must be a boolean");
        }
        return value.booleanValue();
    }

    private static IOException invalidSave(String message) {
        return new IOException("Invalid save file: " + message);
    }

    private static IOException invalidSave(String message, Throwable cause) {
        return new IOException("Invalid save file: " + message, cause);
    }

    private static SaveEntry parseSaveEntry(
            Path path, String baseName, LocalDateTime modifiedAt) {
        if (baseName.length() > TIMESTAMP_SUFFIX_LENGTH
                && baseName.charAt(baseName.length() - TIMESTAMP_SUFFIX_LENGTH) == '_') {
            String timestampText = baseName.substring(
                    baseName.length() - TIMESTAMP_SUFFIX_LENGTH + 1);
            try {
                LocalDateTime timestamp = LocalDateTime.parse(timestampText, TIMESTAMP_FORMAT);
                String name = baseName.substring(0, baseName.length() - TIMESTAMP_SUFFIX_LENGTH);
                return new SaveEntry(name, timestamp, path);
            } catch (DateTimeParseException ignored) {
                // Older or manually named JSON saves use their file modification time.
            }
        }
        return new SaveEntry(baseName, modifiedAt, path);
    }

    public void save(City city, String path) throws IOException {
        Objects.requireNonNull(city, "City cannot be null");
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Save path cannot be empty");
        }

        Path savePath = Path.of(path);
        Path parent = savePath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(savePath, toJson(city), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
    }

    private static String sanitizeName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("Save name cannot be empty");
        }

        String safeName = name.trim()
                .replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_")
                .replaceAll("[ .]+$", "");
        if (safeName.isBlank()) {
            throw new IllegalArgumentException("Save name must contain a valid character");
        }

        int maxLength = 80;
        if (safeName.codePointCount(0, safeName.length()) > maxLength) {
            safeName = safeName.substring(0, safeName.offsetByCodePoints(0, maxLength));
        }
        return safeName;
    }

    private static String toJson(City city) {
        StringBuilder json = new StringBuilder();
        CityGrid grid = city.getCityGrid();
        CityState state = city.getCityState();

        json.append("{\n  \"schemaVersion\": 1,\n  \"city\": {\n")
                .append("    \"name\": ").append(quote(city.getName())).append(",\n")
                .append("    \"budget\": ").append(city.getBudget()).append(",\n")
                .append("    \"tick\": ").append(city.getTick()).append(",\n")
                .append("    \"policy\": ")
                .append(quote(city.getPolicyManager().getPolicyType().name())).append(",\n")
                .append("    \"state\": {\n")
                .append("      \"population\": ").append(state.getPopulation()).append(",\n")
                .append("      \"happiness\": ").append(state.getHappiness()).append(",\n")
                .append("      \"pollution\": ").append(state.getPollution()).append(",\n")
                .append("      \"energy\": ").append(state.getEnergy()).append(",\n")
                .append("      \"income\": ").append(state.getIncome()).append(",\n")
                .append("      \"powerSupply\": ").append(state.getPowerSupply()).append(",\n")
                .append("      \"powerDemand\": ").append(state.getPowerDemand()).append("\n")
                .append("    },\n")
                .append("    \"grid\": {\n")
                .append("      \"width\": ").append(grid.getWidth()).append(",\n")
                .append("      \"height\": ").append(grid.getHeight()).append(",\n")
                .append("      \"buildings\": [");

        boolean firstBuilding = true;
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                Cell cell = grid.getCell(x, y);
                Building building = cell.getBuilding();
                if (building == null) {
                    continue;
                }

                json.append(firstBuilding ? "\n" : ",\n");
                appendBuilding(json, cell, building);
                firstBuilding = false;
            }
        }
        if (!firstBuilding) {
            json.append('\n');
        }
        return json.append("      ]\n    }\n  }\n}\n").toString();
    }

    private static void appendBuilding(StringBuilder json, Cell cell, Building building) {
        json.append("        {\"x\": ").append(cell.getX())
                .append(", \"y\": ").append(cell.getY())
                .append(", \"terrain\": ").append(quote(cell.getTerrainType().name()))
                .append(", \"accessible\": ").append(cell.isAccessible())
                .append(", \"building\": {\"type\": ").append(quote(buildingType(building)))
                .append(", \"id\": ").append(quote(building.getId()))
                .append(", \"cost\": ").append(building.getCost())
                .append(", \"maintenance\": ").append(building.getMaintenance())
                .append(", \"pollutionProduced\": ").append(building.getPollutionProduced());

        if (building instanceof House house) {
            json.append(", \"capacity\": ").append(house.getCapacity())
                    .append(", \"hasEnergy\": ").append(house.hasEnergy());
        } else if (building instanceof FactoryBuilding factory) {
            json.append(", \"workersNeeded\": ").append(factory.getWorkerNeeded())
                    .append(", \"production\": ").append(factory.getProduction());
        } else if (building instanceof Park park) {
            json.append(", \"pollutionReduction\": ").append(park.getPollutionReduction());
        } else if (building instanceof PowerPlant powerPlant) {
            json.append(", \"energyProduced\": ").append(powerPlant.getEnergyProduced())
                    .append(", \"energyRange\": ").append(powerPlant.getEnergyRadius());
        } else if (building instanceof Shop shop) {
            json.append(", \"incomeBonus\": ").append(shop.getIncomeBonus());
        }
        json.append("}}");
    }

    private static String buildingType(Building building) {
        if (building instanceof House) return BuildingType.HOUSE.name();
        if (building instanceof FactoryBuilding) return BuildingType.FACTORY.name();
        if (building instanceof Park) return BuildingType.PARK.name();
        if (building instanceof PowerPlant) return BuildingType.POWER_PLANT.name();
        if (building instanceof Shop) return BuildingType.SHOP.name();
        if (building instanceof Road) return BuildingType.ROAD.name();
        throw new IllegalArgumentException(
                "Unsupported building type: " + building.getClass().getName());
    }

    private static String quote(String value) {
        StringBuilder escaped = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.append('"').toString();
    }

    public record SaveEntry(String name, LocalDateTime timestamp, Path path) {
    }

    public String serializeEventLog(City city) {

        if (city == null) {
            throw new IllegalArgumentException(
                    "City cannot be null");
        }

        return EventLogJson.serialize(city.getEvents());
    }

    public String serializeMetricHistory(City city) {

        if (city == null) {
            throw new IllegalArgumentException(
                    "City cannot be null");
        }

        return MetricHistoryJson.serialize(
                city.getMetricHistory()
        );
    }
}