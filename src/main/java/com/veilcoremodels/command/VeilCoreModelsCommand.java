package com.veilcoremodels.command;

import com.veilcoremodels.VeilCoreModelsPlugin;
import com.veilcoremodels.model.ActiveModel;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class VeilCoreModelsCommand implements CommandExecutor, TabCompleter {

    private final VeilCoreModelsPlugin plugin;

    public VeilCoreModelsCommand(VeilCoreModelsPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        var cmd = plugin.getCommand("veilcoremodels");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        return switch (args[0].toLowerCase()) {
            case "spawn" -> handleSpawn(sender, args);
            case "remove" -> handleRemove(sender, args);
            case "animate" -> handleAnimate(sender, args);
            case "stop" -> handleStop(sender, args);
            case "attach" -> handleAttach(sender, args);
            case "detach" -> handleDetach(sender, args);
            case "list" -> handleList(sender, args);
            case "reload" -> handleReload(sender, args);
            case "debug" -> handleDebug(sender, args);
            default -> { sendHelp(sender); yield true; }
        };
    }

    private boolean handleSpawn(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /vc spawn <model> [x y z]").color(NamedTextColor.RED));
            return true;
        }

        String modelId = args[1].toLowerCase();
        Location loc;

        if (args.length >= 5) {
            try {
                double x = Double.parseDouble(args[2]);
                double y = Double.parseDouble(args[3]);
                double z = Double.parseDouble(args[4]);
                var world = sender instanceof Player p ? p.getWorld() : plugin.getServer().getWorlds().get(0);
                loc = new Location(world, x, y, z);
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid coordinates.").color(NamedTextColor.RED));
                return true;
            }
        } else if (sender instanceof Player player) {
            loc = player.getLocation();
        } else {
            sender.sendMessage(Component.text("Console must specify coordinates: /vc spawn <model> <x> <y> <z>").color(NamedTextColor.RED));
            return true;
        }

        ActiveModel model = plugin.getModelManager().spawnModel(modelId, loc);
        if (model == null) {
            sender.sendMessage(Component.text("Blueprint not found: " + modelId).color(NamedTextColor.RED));
            sender.sendMessage(Component.text("Available: " + String.join(", ", plugin.getBlueprintManager().getBlueprints().keySet())).color(NamedTextColor.GRAY));
            return true;
        }

        sender.sendMessage(Component.text("Spawned model '" + modelId + "' with ID: " + model.getId()).color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleRemove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /vc remove <id|nearest|all>").color(NamedTextColor.RED));
            return true;
        }

        String target = args[1].toLowerCase();

        if ("all".equals(target)) {
            int count = plugin.getModelManager().getModels().size();
            plugin.getModelManager().removeAll();
            sender.sendMessage(Component.text("Removed " + count + " models.").color(NamedTextColor.GREEN));
            return true;
        }

        if ("nearest".equals(target)) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Only players can use 'nearest'.").color(NamedTextColor.RED));
                return true;
            }
            ActiveModel nearest = plugin.getModelManager().getNearestModel(player.getLocation());
            if (nearest == null) {
                sender.sendMessage(Component.text("No models found nearby.").color(NamedTextColor.RED));
                return true;
            }
            plugin.getModelManager().removeModel(nearest);
            sender.sendMessage(Component.text("Removed model: " + nearest.getId()).color(NamedTextColor.GREEN));
            return true;
        }

        ActiveModel model = plugin.getModelManager().getModel(target);
        if (model == null) {
            sender.sendMessage(Component.text("Model not found: " + target).color(NamedTextColor.RED));
            return true;
        }
        plugin.getModelManager().removeModel(model);
        sender.sendMessage(Component.text("Removed model: " + target).color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleAnimate(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Component.text("Usage: /vc animate <id|nearest> <animation> [speed]").color(NamedTextColor.RED));
            return true;
        }

        ActiveModel model = resolveModel(sender, args[1]);
        if (model == null) return true;

        String animName = args[2];
        float speed = args.length >= 4 ? parseFloat(args[3], 1.0f) : 1.0f;

        if (!model.getBlueprint().getAnimations().containsKey(animName)) {
            sender.sendMessage(Component.text("Animation not found: " + animName).color(NamedTextColor.RED));
            sender.sendMessage(Component.text("Available: " + String.join(", ", model.getBlueprint().getAnimations().keySet())).color(NamedTextColor.GRAY));
            return true;
        }

        plugin.getAnimationManager().playAnimation(model, animName, speed);
        sender.sendMessage(Component.text("Playing animation '" + animName + "' on " + model.getId() + " at " + speed + "x speed").color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleStop(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /vc stop <id|nearest> [animation]").color(NamedTextColor.RED));
            return true;
        }

        ActiveModel model = resolveModel(sender, args[1]);
        if (model == null) return true;

        String animName = args.length >= 3 ? args[2] : null;
        plugin.getAnimationManager().stopAnimation(model, animName);
        sender.sendMessage(Component.text("Stopped " + (animName != null ? animName : "all animations") + " on " + model.getId()).color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleAttach(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can attach models.").color(NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /vc attach <model> [entity-selector]").color(NamedTextColor.RED));
            return true;
        }

        String modelId = args[1].toLowerCase();

        // Find target entity - look at the nearest entity or use selector
        LivingEntity target = null;
        if (args.length >= 3) {
            try {
                List<Entity> entities = player.getServer().selectEntities(sender, args[2]);
                for (Entity e : entities) {
                    if (e instanceof LivingEntity le && !(e instanceof Player)) {
                        target = le;
                        break;
                    }
                }
            } catch (Exception e) {
                sender.sendMessage(Component.text("Invalid entity selector.").color(NamedTextColor.RED));
                return true;
            }
        } else {
            // Target the entity the player is looking at
            var nearbyEntities = player.getNearbyEntities(10, 10, 10);
            double minDist = Double.MAX_VALUE;
            for (Entity e : nearbyEntities) {
                if (e instanceof LivingEntity le && !(e instanceof Player)) {
                    double dist = e.getLocation().distanceSquared(player.getLocation());
                    if (dist < minDist) {
                        minDist = dist;
                        target = le;
                    }
                }
            }
        }

        if (target == null) {
            sender.sendMessage(Component.text("No target entity found.").color(NamedTextColor.RED));
            return true;
        }

        ActiveModel model = plugin.getModelManager().spawnModel(modelId, target.getLocation());
        if (model == null) {
            sender.sendMessage(Component.text("Blueprint not found: " + modelId).color(NamedTextColor.RED));
            return true;
        }

        plugin.getModelManager().attachToEntity(model, target);
        sender.sendMessage(Component.text("Attached '" + modelId + "' to " + target.getType().name()).color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleDetach(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can detach models.").color(NamedTextColor.RED));
            return true;
        }

        LivingEntity target = null;
        if (args.length >= 2) {
            try {
                List<Entity> entities = player.getServer().selectEntities(sender, args[1]);
                for (Entity e : entities) {
                    if (e instanceof LivingEntity le) { target = le; break; }
                }
            } catch (Exception ignored) {}
        }

        if (target == null) {
            sender.sendMessage(Component.text("No target entity found.").color(NamedTextColor.RED));
            return true;
        }

        plugin.getModelManager().detach(target);
        sender.sendMessage(Component.text("Detached model from " + target.getType().name()).color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleList(CommandSender sender, String[] args) {
        var models = plugin.getModelManager().getModels();
        if (models.isEmpty()) {
            sender.sendMessage(Component.text("No active models.").color(NamedTextColor.GRAY));
            return true;
        }

        sender.sendMessage(Component.text("Active Models (" + models.size() + "):").color(NamedTextColor.GOLD));
        for (ActiveModel model : models.values()) {
            Location loc = model.getLocation();
            String locStr = String.format("%.1f, %.1f, %.1f", loc.getX(), loc.getY(), loc.getZ());
            sender.sendMessage(Component.text("  " + model.getId() + " - " + model.getBlueprint().getId() + " @ " + locStr).color(NamedTextColor.YELLOW));
        }
        return true;
    }

    private boolean handleReload(CommandSender sender, String[] args) {
        sender.sendMessage(Component.text("Reloading VeilCoreModels...").color(NamedTextColor.YELLOW));
        plugin.reload();
        sender.sendMessage(Component.text("VeilCoreModels reloaded!").color(NamedTextColor.GREEN));
        return true;
    }

    private boolean handleDebug(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /vc debug <id|nearest>").color(NamedTextColor.RED));
            return true;
        }

        ActiveModel model = resolveModel(sender, args[1]);
        if (model == null) return true;

        var bp = model.getBlueprint();
        sender.sendMessage(Component.text("--- Debug: " + model.getId() + " ---").color(NamedTextColor.GOLD));
        sender.sendMessage(Component.text("  Blueprint: " + bp.getId()).color(NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("  Bones: " + bp.getTotalBones()).color(NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("  Elements: " + bp.getTotalElements()).color(NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("  Animations: " + String.join(", ", bp.getAnimations().keySet())).color(NamedTextColor.YELLOW));

        var player = plugin.getAnimationManager().getPlayer(model);
        if (player != null && player.hasActiveAnimations()) {
            sender.sendMessage(Component.text("  Playing: " + String.join(", ", player.getActiveAnimationNames())).color(NamedTextColor.AQUA));
        }
        return true;
    }

    private ActiveModel resolveModel(CommandSender sender, String target) {
        if ("nearest".equalsIgnoreCase(target)) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Only players can use 'nearest'.").color(NamedTextColor.RED));
                return null;
            }
            ActiveModel nearest = plugin.getModelManager().getNearestModel(player.getLocation());
            if (nearest == null) {
                sender.sendMessage(Component.text("No models found nearby.").color(NamedTextColor.RED));
                return null;
            }
            return nearest;
        }

        ActiveModel model = plugin.getModelManager().getModel(target);
        if (model == null) {
            sender.sendMessage(Component.text("Model not found: " + target).color(NamedTextColor.RED));
        }
        return model;
    }

    private float parseFloat(String s, float defaultVal) {
        try { return Float.parseFloat(s); }
        catch (NumberFormatException e) { return defaultVal; }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("--- VeilCoreModels Commands ---").color(NamedTextColor.GOLD));
        sender.sendMessage(Component.text("/vc spawn <model> [x y z]").color(NamedTextColor.YELLOW).append(Component.text(" - Spawn a model").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/vc remove <id|nearest|all>").color(NamedTextColor.YELLOW).append(Component.text(" - Remove model(s)").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/vc animate <id|nearest> <anim> [speed]").color(NamedTextColor.YELLOW).append(Component.text(" - Play animation").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/vc stop <id|nearest> [anim]").color(NamedTextColor.YELLOW).append(Component.text(" - Stop animation").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/vc attach <model> [selector]").color(NamedTextColor.YELLOW).append(Component.text(" - Attach to entity").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/vc detach [selector]").color(NamedTextColor.YELLOW).append(Component.text(" - Detach from entity").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/vc list").color(NamedTextColor.YELLOW).append(Component.text(" - List active models").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/vc debug <id|nearest>").color(NamedTextColor.YELLOW).append(Component.text(" - Debug info").color(NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/vc reload").color(NamedTextColor.YELLOW).append(Component.text(" - Reload blueprints & pack").color(NamedTextColor.GRAY)));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filterStartsWith(List.of("spawn", "remove", "animate", "stop", "attach", "detach", "list", "debug", "reload"), args[0]);
        }

        if (args.length == 2) {
            return switch (args[0].toLowerCase()) {
                case "spawn", "attach" -> filterStartsWith(new ArrayList<>(plugin.getBlueprintManager().getBlueprints().keySet()), args[1]);
                case "remove" -> {
                    List<String> options = new ArrayList<>(plugin.getModelManager().getModels().keySet());
                    options.add("nearest");
                    options.add("all");
                    yield filterStartsWith(options, args[1]);
                }
                case "animate", "stop", "debug" -> {
                    List<String> options = new ArrayList<>(plugin.getModelManager().getModels().keySet());
                    options.add("nearest");
                    yield filterStartsWith(options, args[1]);
                }
                default -> List.of();
            };
        }

        if (args.length == 3 && "animate".equalsIgnoreCase(args[0])) {
            ActiveModel model = resolveModelSilent(sender, args[1]);
            if (model != null) {
                return filterStartsWith(new ArrayList<>(model.getBlueprint().getAnimations().keySet()), args[2]);
            }
        }

        return List.of();
    }

    private ActiveModel resolveModelSilent(CommandSender sender, String target) {
        if ("nearest".equalsIgnoreCase(target) && sender instanceof Player player) {
            return plugin.getModelManager().getNearestModel(player.getLocation());
        }
        return plugin.getModelManager().getModel(target);
    }

    private List<String> filterStartsWith(List<String> options, String prefix) {
        String lower = prefix.toLowerCase();
        return options.stream()
            .filter(s -> s.toLowerCase().startsWith(lower))
            .collect(Collectors.toList());
    }
}
