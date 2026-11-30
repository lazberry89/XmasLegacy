package org.lazberry.xmaslegacy.casino.games.SlotMachine;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lazberry.xmaslegacy.XmasLegacy;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Each reel is a column of full blocks sliding down: the symbol in the reel position, the previous one below it
 * and the next one above it. A fourth display fills the gap the moving column leaves at either end.
 */
public class SlotAnimationController {
    private static final int DISPLAYS = 4;
    /** On average; it starts twice as fast and slows down. */
    private static final int TICKS_PER_SYMBOL = 5;
    /** Just under a block, so a symbol behind the casing above or below the reel does not flicker through it. */
    private static final float WIDTH = 0.999f;
    /** A display waiting at an end stays behind the ones sliding over it. */
    private static final float WAITING_WIDTH = 0.997f;

    private final XmasLegacy plugin;
    private final SlotMachine machine;
    private final Reel[] reels = {new Reel(), new Reel(), new Reel()};

    public SlotAnimationController(XmasLegacy plugin, SlotMachine machine) {
        this.plugin = plugin;
        this.machine = machine;
    }

    public void startSpin(Symbol finalSym1, Symbol finalSym2, Symbol finalSym3, Runnable onComplete) {
        int reel3Time = (finalSym1 == finalSym2) ? 100 : 80;

        reels[0].spin(machine.getSlot1(), finalSym1, 40, 1.0f);
        reels[1].spin(machine.getSlot2(), finalSym2, 60, 1.2f);
        reels[2].spin(machine.getSlot3(), finalSym3, reel3Time, 1.5f);

        Bukkit.getScheduler().runTaskLater(plugin, onComplete, reel3Time + 5L);
    }

    public void removeDisplays() {
        for (Reel reel : reels) reel.remove();
    }

    /** The symbol number a display shows; always within (position - 2, position + 2]. */
    static int symbolIndex(int display, double position) {
        return display + DISPLAYS * (Math.floorDiv((int) Math.floor(position - 2 - display), DISPLAYS) + 1);
    }

    private class Reel {
        private final BlockDisplay[] displays = new BlockDisplay[DISPLAYS];
        private final int[] shown = new int[DISPLAYS];
        private int position = 0;
        private @Nullable Location location;

        void spin(Location loc, Symbol finalSymbol, int duration, float soundPitch) {
            spawn(loc);
            int start = position;
            int distance = duration / TICKS_PER_SYMBOL;
            position = start + distance;

            new BukkitRunnable() {
                int ticks = 0;

                @Override
                public void run() {
                    ticks++;
                    double left = 1 - (double) ticks / duration;
                    show(start + distance * (1 - left * left), start + distance, finalSymbol);
                    if (ticks < duration) return;

                    cancel();
                    loc.getWorld().playSound(loc, Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f, soundPitch);
                }
            }.runTaskTimer(plugin, 1L, 1L);
        }

        private void spawn(Location loc) {
            boolean alive = loc.equals(location); // false when the reel was set again
            for (BlockDisplay display : displays) alive &= display != null && display.isValid();
            if (alive) return;

            remove();
            location = loc;
            for (int i = 0; i < DISPLAYS; i++) {
                shown[i] = Integer.MIN_VALUE;
                // A block display is drawn from its corner, so the block's own location lines it up.
                displays[i] = loc.getWorld().spawn(loc, BlockDisplay.class, d -> {
                    d.setPersistent(false);
                    d.setBrightness(new Display.Brightness(15, 15)); // black if a solid block is left in the reel position
                });
            }
            show(position, position, Symbol.NO_LUCK);
        }

        private void show(double at, int finalIndex, Symbol finalSymbol) {
            for (int i = 0; i < DISPLAYS; i++) {
                BlockDisplay display = displays[i];
                int index = symbolIndex(i, at);
                boolean swapped = shown[i] != index; // covered at the bottom, starts over at the top
                if (swapped) {
                    shown[i] = index;
                    Symbol[] symbols = Symbol.values();
                    Symbol symbol = index == finalIndex ? finalSymbol : symbols[ThreadLocalRandom.current().nextInt(symbols.length)];
                    display.setBlock(symbol.getShowMaterial().createBlockData());
                }

                double offset = index - at;
                float width = Math.abs(offset) > 1 ? WAITING_WIDTH : WIDTH;
                float inset = (1 - width) / 2;
                display.setInterpolationDelay(0);
                display.setInterpolationDuration(swapped ? 0 : 1);
                display.setTransformation(new Transformation(
                        new Vector3f(inset, (float) Math.clamp(offset, -1, 1), inset), new Quaternionf(),
                        new Vector3f(width, 1, width), new Quaternionf()));
            }
        }

        void remove() {
            for (BlockDisplay display : displays)
                if (display != null) display.remove();
        }
    }
}
