package com.exode.exodeholograms.command;

import com.exode.exodeholograms.ExodeHolograms;
import com.exode.exodeholograms.animation.AnimationType;
import com.exode.exodeholograms.hologram.Hologram;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ExodeCommand implements CommandExecutor, TabCompleter {

    private static final String PREFIX = "§5[ExodeHolograms] §d";
    private static final List<String> SUBS = Arrays.asList(
            "create", "delete", "list", "movehere", "additem", "clearitems",
            "setcore", "settext", "animation", "reload");

    private final ExodeHolograms plugin;

    public ExodeCommand(ExodeHolograms plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "create" -> {
                Player p = requirePlayer(sender);
                if (p == null) return true;
                if (args.length < 2) {
                    sender.sendMessage(PREFIX + "Uso: /eholo create <nombre> [animacion]");
                    return true;
                }
                if (plugin.getManager().get(args[1]) != null) {
                    sender.sendMessage(PREFIX + "Ya existe un holograma con ese nombre.");
                    return true;
                }
                AnimationType type = args.length >= 3 ? AnimationType.from(args[2]) : AnimationType.FUSION;
                if (type == null) {
                    sender.sendMessage(PREFIX + "Animación desconocida. Opciones: " + AnimationType.names());
                    return true;
                }
                Hologram h = plugin.getManager().create(args[1], p.getLocation(), type);
                sender.sendMessage(PREFIX + "Holograma §5" + h.getName() + "§d creado con animación §5" + type.name() + "§d.");
            }
            case "delete" -> {
                if (args.length < 2) {
                    sender.sendMessage(PREFIX + "Uso: /eholo delete <nombre>");
                    return true;
                }
                if (plugin.getManager().delete(args[1])) {
                    sender.sendMessage(PREFIX + "Holograma eliminado.");
                } else {
                    sender.sendMessage(PREFIX + "No existe el holograma §5" + args[1] + "§d.");
                }
            }
            case "list" -> {
                if (plugin.getManager().all().isEmpty()) {
                    sender.sendMessage(PREFIX + "No hay hologramas creados.");
                    return true;
                }
                sender.sendMessage(PREFIX + "Hologramas:");
                for (Hologram h : plugin.getManager().all()) {
                    sender.sendMessage("§d - §5" + h.getName() + " §7(" + h.getType().name() + ", "
                            + h.getBase().getBlockX() + ", " + h.getBase().getBlockY() + ", " + h.getBase().getBlockZ() + ")");
                }
            }
            case "movehere" -> {
                Player p = requirePlayer(sender);
                if (p == null) return true;
                Hologram h = find(sender, args);
                if (h == null) return true;
                h.moveTo(p.getLocation());
                h.respawn();
                plugin.getManager().save();
                sender.sendMessage(PREFIX + "Holograma movido a tu posición.");
            }
            case "additem" -> {
                Player p = requirePlayer(sender);
                if (p == null) return true;
                Hologram h = find(sender, args);
                if (h == null) return true;
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    sender.sendMessage(PREFIX + "Debes tener un ítem en la mano principal.");
                    return true;
                }
                ItemStack one = hand.clone();
                one.setAmount(1);
                h.addItem(one);
                h.respawn();
                plugin.getManager().save();
                sender.sendMessage(PREFIX + "Ítem añadido a la animación.");
            }
            case "clearitems" -> {
                Hologram h = find(sender, args);
                if (h == null) return true;
                h.clearItems();
                h.respawn();
                plugin.getManager().save();
                sender.sendMessage(PREFIX + "Ítems orbitales eliminados.");
            }
            case "setcore" -> {
                Player p = requirePlayer(sender);
                if (p == null) return true;
                Hologram h = find(sender, args);
                if (h == null) return true;
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    sender.sendMessage(PREFIX + "Debes tener un ítem en la mano principal.");
                    return true;
                }
                ItemStack one = hand.clone();
                one.setAmount(1);
                h.setCoreItem(one);
                h.respawn();
                plugin.getManager().save();
                sender.sendMessage(PREFIX + "Ítem central actualizado.");
            }
            case "settext" -> {
                Hologram h = find(sender, args);
                if (h == null) return true;
                if (args.length < 3) {
                    sender.sendMessage(PREFIX + "Uso: /eholo settext <nombre> <texto...> (usa & para colores)");
                    return true;
                }
                h.setText(String.join(" ", Arrays.copyOfRange(args, 2, args.length)));
                h.respawn();
                plugin.getManager().save();
                sender.sendMessage(PREFIX + "Texto actualizado.");
            }
            case "animation" -> {
                Hologram h = find(sender, args);
                if (h == null) return true;
                if (args.length < 3) {
                    sender.sendMessage(PREFIX + "Uso: /eholo animation <nombre> <tipo>. Tipos: " + AnimationType.names());
                    return true;
                }
                AnimationType type = AnimationType.from(args[2]);
                if (type == null) {
                    sender.sendMessage(PREFIX + "Animación desconocida. Opciones: " + AnimationType.names());
                    return true;
                }
                h.setType(type);
                plugin.getManager().save();
                sender.sendMessage(PREFIX + "Animación cambiada a §5" + type.name() + "§d.");
            }
            case "reload" -> {
                plugin.reloadAll();
                sender.sendMessage(PREFIX + "Configuración y hologramas recargados.");
            }
            default -> help(sender);
        }
        return true;
    }

    private Hologram find(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX + "Debes indicar el nombre del holograma.");
            return null;
        }
        Hologram h = plugin.getManager().get(args[1]);
        if (h == null) {
            sender.sendMessage(PREFIX + "No existe el holograma §5" + args[1] + "§d.");
        }
        return h;
    }

    private Player requirePlayer(CommandSender sender) {
        if (sender instanceof Player p) return p;
        sender.sendMessage(PREFIX + "Este comando solo puede usarse en el juego.");
        return null;
    }

    private void help(CommandSender s) {
        s.sendMessage("§5§l== ExodeHolograms ==");
        s.sendMessage("§d/eholo create <nombre> [animacion] §7- Crea un holograma animado");
        s.sendMessage("§d/eholo delete <nombre> §7- Elimina un holograma");
        s.sendMessage("§d/eholo list §7- Lista los hologramas");
        s.sendMessage("§d/eholo movehere <nombre> §7- Mueve el holograma a tu posición");
        s.sendMessage("§d/eholo additem <nombre> §7- Añade el ítem de tu mano a la animación");
        s.sendMessage("§d/eholo clearitems <nombre> §7- Quita los ítems orbitales");
        s.sendMessage("§d/eholo setcore <nombre> §7- Usa el ítem de tu mano como núcleo");
        s.sendMessage("§d/eholo settext <nombre> <texto> §7- Texto flotante (colores con &)");
        s.sendMessage("§d/eholo animation <nombre> <tipo> §7- Cambia la animación (" + AnimationType.names() + ")");
        s.sendMessage("§d/eholo reload §7- Recarga configuración y hologramas");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : SUBS) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
            }
        } else if (args.length == 2 && !args[0].equalsIgnoreCase("create")) {
            for (Hologram h : plugin.getManager().all()) {
                if (h.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(h.getName());
                }
            }
        } else if (args.length == 3 && (args[0].equalsIgnoreCase("create") || args[0].equalsIgnoreCase("animation"))) {
            for (AnimationType t : AnimationType.values()) {
                if (t.name().toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT))) {
                    out.add(t.name());
                }
            }
        }
        return out;
    }
}
