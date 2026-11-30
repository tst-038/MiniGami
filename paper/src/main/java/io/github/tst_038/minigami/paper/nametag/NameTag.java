package io.github.tst_038.minigami.paper.nametag;

import io.github.tst_038.minigami.core.nametag.TagVisibility;
import io.github.tst_038.minigami.core.scope.Scope;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * The name above one player's head: text displays riding the player, so the client moves them with the player every frame
 * and they can't fall behind. Vanilla draws a name tag twice, and so do we, with two displays: the veil, faint and with the
 * dark background, drawn through walls; and over it the face, the name in full where nothing is in front of it. Nobody sees
 * either until shown to them, and neither is saved with the world, so a crash leaves nothing behind.
 */
final class NameTag {

    /** The vanilla tag's bottom edge sits this far above the head; a display's text grows upwards from where it is. */
    private static final float HEIGHT = 0.275f;
    /** The alpha vanilla draws the faint name with. */
    private static final byte FAINT = 0x20;
    private static final Color CLEAR = Color.fromARGB(0, 0, 0, 0);
    private static final Display.Brightness FULL_BRIGHT = new Display.Brightness(15, 15);

    private final UUID owner;
    private final TextDisplay veil;
    private final TextDisplay face;
    /** Removes both displays; owned by the match's scope, so they go with it even if nothing else removes them. */
    private final Scope scope;
    private final List<Removal> removals;
    private TagVisibility.Owner state;

    private NameTag(UUID owner, TextDisplay veil, TextDisplay face, Scope scope, List<Removal> removals, TagVisibility.Owner state) {
        this.owner = owner;
        this.veil = veil;
        this.face = face;
        this.scope = scope;
        this.removals = removals;
        this.state = state;
    }

    /**
     * Puts a new tag on the player.
     *
     * @param match the scope the tag lives in at most; closing it removes the tag
     * @return empty if the player can't carry it, as when a plugin cancels the mount
     */
    static Optional<NameTag> attach(Player player, Component name, TagVisibility.Owner state, Scope match) {
        var where = player.getLocation();
        var scope = match.child();
        var veilRemoval = scope.register(new Removal(where.getWorld().spawn(where, TextDisplay.class, display -> {
            style(display, name);
            display.setDefaultBackground(true);
            display.setTextOpacity(FAINT);
        })));
        var faceRemoval = scope.register(new Removal(where.getWorld().spawn(where, TextDisplay.class, display -> {
            style(display, name);
            display.setDefaultBackground(false);
            display.setBackgroundColor(CLEAR);
            display.setSeeThrough(false);
            display.setBrightness(FULL_BRIGHT);
        })));
        var veil = veilRemoval.display();
        var face = faceRemoval.display();
        if (!player.addPassenger(veil) || !player.addPassenger(face)) {
            scope.close();
            return Optional.empty();
        }
        var tag = new NameTag(player.getUniqueId(), veil, face, scope, List.of(veilRemoval, faceRemoval), state);
        tag.look(TagVisibility.look(state.sneaking()));
        return Optional.of(tag);
    }

    /** Set before the display enters the world, so nobody sees it for a moment as it is made. */
    private static void style(TextDisplay display, Component name) {
        display.setPersistent(false);
        display.setVisibleByDefault(false);
        display.text(name);
        display.setBillboard(Display.Billboard.CENTER);
        display.setAlignment(TextDisplay.TextAlignment.CENTER);
        display.setShadowed(false);
        display.setTransformation(new Transformation(new Vector3f(0, HEIGHT, 0), new AxisAngle4f(), new Vector3f(1, 1, 1), new AxisAngle4f()));
    }

    UUID owner() {
        return owner;
    }

    List<UUID> displays() {
        return List.of(veil.getUniqueId(), face.getUniqueId());
    }

    Component name() {
        return face.text();
    }

    TagVisibility.Owner state() {
        return state;
    }

    /** Whether both displays still exist and ride the player, in the player's world: a vanilla teleport can leave them behind. */
    boolean isOn(Player player) {
        return veil.isValid() && face.isValid() && player.equals(veil.getVehicle()) && player.equals(face.getVehicle())
                && veil.getWorld().equals(player.getWorld()) && face.getWorld().equals(player.getWorld());
    }

    /** Takes the new state; the text and the look are only sent when they change. */
    void update(Component name, TagVisibility.Owner next) {
        if (!name.equals(face.text())) {
            veil.text(name);
            face.text(name);
        }
        if (next.sneaking() != state.sneaking()) {
            look(TagVisibility.look(next.sneaking()));
        }
        state = next;
    }

    private void look(TagVisibility.Look look) {
        veil.setSeeThrough(look.seeThrough());
        // A display's view range is in units of 64 blocks, scaled by the client's entity distance like any entity.
        var range = look.rangeBlocks() / 64f;
        veil.setViewRange(range);
        face.setViewRange(range);
    }

    /** Shows the tag to the viewer as it looks now, or hides it. */
    void show(Plugin plugin, Player viewer, boolean shown) {
        set(plugin, viewer, veil, shown);
        set(plugin, viewer, face, shown && TagVisibility.look(state.sneaking()).face());
    }

    private static void set(Plugin plugin, Player viewer, TextDisplay display, boolean shown) {
        if (shown) {
            viewer.showEntity(plugin, display);
        } else {
            viewer.hideEntity(plugin, display);
        }
    }

    /** Closing twice is harmless. */
    void remove() {
        scope.close();
    }

    /** Removes the tag while something else is removing one of its displays, which mustn't be removed again from within its own removal. */
    void removeAround(UUID going) {
        removals.stream().filter(removal -> removal.display().getUniqueId().equals(going)).forEach(Removal::forget);
        scope.close();
    }

    private static final class Removal implements AutoCloseable {

        private final TextDisplay display;
        private boolean forgotten;

        Removal(TextDisplay display) {
            this.display = display;
        }

        TextDisplay display() {
            return display;
        }

        void forget() {
            forgotten = true;
        }

        @Override
        public void close() {
            if (!forgotten) {
                display.remove();
            }
        }
    }
}
