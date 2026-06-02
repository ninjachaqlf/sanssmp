package fr.sanssmp;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Définition des 6 épées custom du Sans SMP.
 * Chaque épée a un identifiant, un matériau, un nom coloré, une capacité,
 * un temps de recharge (cooldown en secondes) et une description (lore).
 */
public enum SwordType {

    DASH("dash", Material.DIAMOND_SWORD,
            ChatColor.AQUA + "" + ChatColor.BOLD + "Dash Sword",
            ChatColor.AQUA + "\u26A1 Dash fulgurant", 6,
            Arrays.asList(
                    ChatColor.GRAY + "Propulse-toi en avant en un \u00E9clair.",
                    ChatColor.DARK_GRAY + "Clic droit pour activer")),

    FOUDRE("foudre", Material.GOLDEN_SWORD,
            ChatColor.YELLOW + "" + ChatColor.BOLD + "Lame de Foudre",
            ChatColor.YELLOW + "\uD83C\uDF29 Frappe c\u00E9leste", 10,
            Arrays.asList(
                    ChatColor.GRAY + "Invoque un \u00E9clair sur ta cible",
                    ChatColor.GRAY + "et inflige des d\u00E9g\u00E2ts de zone.",
                    ChatColor.DARK_GRAY + "Clic droit pour activer")),

    GLACE("glace", Material.DIAMOND_SWORD,
            ChatColor.AQUA + "" + ChatColor.BOLD + "Lame de Glace",
            ChatColor.AQUA + "\u2744 Gel instantan\u00E9", 8,
            Arrays.asList(
                    ChatColor.GRAY + "Fige ta cible et la ralentit.",
                    ChatColor.DARK_GRAY + "Clic droit pour activer")),

    VAMPIRE("vampire", Material.NETHERITE_SWORD,
            ChatColor.DARK_RED + "" + ChatColor.BOLD + "Lame Vampirique",
            ChatColor.RED + "\uD83E\uDE78 Vol de vie", 0,
            Arrays.asList(
                    ChatColor.GRAY + "Chaque coup port\u00E9 te rend",
                    ChatColor.GRAY + "une partie de tes points de vie.",
                    ChatColor.DARK_GRAY + "Capacit\u00E9 passive")),

    VIDE("vide", Material.NETHERITE_SWORD,
            ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Lame du Vide",
            ChatColor.LIGHT_PURPLE + "\uD83C\uDF00 T\u00E9l\u00E9portation", 8,
            Arrays.asList(
                    ChatColor.GRAY + "T\u00E9l\u00E9porte-toi vers le bloc vis\u00E9.",
                    ChatColor.DARK_GRAY + "Clic droit pour activer")),

    EXPLOSIVE("explosive", Material.GOLDEN_SWORD,
            ChatColor.GOLD + "" + ChatColor.BOLD + "Lame Explosive",
            ChatColor.GOLD + "\uD83D\uDCA5 Onde de choc", 12,
            Arrays.asList(
                    ChatColor.GRAY + "D\u00E9clenche une explosion qui",
                    ChatColor.GRAY + "repousse les ennemis (sans casser les blocs).",
                    ChatColor.DARK_GRAY + "Clic droit pour activer"));

    private final String id;
    private final Material material;
    private final String displayName;
    private final String ability;
    private final int cooldown; // en secondes (0 = pas de cooldown / passif)
    private final List<String> loreLines;

    SwordType(String id, Material material, String displayName, String ability,
              int cooldown, List<String> loreLines) {
        this.id = id;
        this.material = material;
        this.displayName = displayName;
        this.ability = ability;
        this.cooldown = cooldown;
        this.loreLines = loreLines;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public int getCooldown() { return cooldown; }

    /** Crée l'item de l'épée, taggé pour être reconnu par le plugin. */
    public ItemStack createItem(NamespacedKey key) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(displayName);

            List<String> lore = new ArrayList<>();
            lore.add(ability);
            lore.add("");
            lore.addAll(loreLines);
            lore.add("");
            lore.add(ChatColor.DARK_AQUA + "" + ChatColor.ITALIC + "\u00C9p\u00E9e l\u00E9gendaire du Sans SMP");
            meta.setLore(lore);

            // Effet de brillance (glow) sans enchantement r\u00E9el (Minecraft 1.20.5+)
            meta.setEnchantmentGlintOverride(true);
            meta.setUnbreakable(true);
            meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);

            // Tag interne pour identifier l'\u00E9p\u00E9e
            meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
            item.setItemMeta(meta);
        }
        return item;
    }

    /** Retrouve le type d'épée à partir d'un item (ou null si ce n'en est pas une). */
    public static SwordType fromItem(ItemStack item, NamespacedKey key) {
        if (item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        String id = meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (id == null) return null;
        return fromId(id);
    }

    /** Retrouve un type d'épée par son identifiant texte (ex: "dash"). */
    public static SwordType fromId(String id) {
        if (id == null) return null;
        for (SwordType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return null;
    }
}
