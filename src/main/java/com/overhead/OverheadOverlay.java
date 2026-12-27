package com.overhead;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import javax.inject.Inject;

import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Prayer;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

public class OverheadOverlay extends Overlay
{
    // Indices into each entry of plugin.prayerImages
    private static final int BIG_IMAGE = 0;
    private static final int MEDIUM_IMAGE = 1;
    private static final int SMALL_IMAGE = 2;

    // Big icons: x offset of each icon
    private static final int[] BIG_WITH_OVERHEAD = {-30, 30, -60, 60, -90, 90, -120, 120};
    private static final int[] BIG_EVEN_COUNT = {-15, 15, -45, 45, -75, 75, -105, 105};
    private static final int[] BIG_ODD_COUNT = {0, -30, 30, -60, 60, -90, 90, -120, 120};

    // Small and medium icons: [prayer count - 1][icon][x, y]
    private static final int[][][] SMALL_WITH_OVERHEAD = {
            {{-7, 0}},
            {{-7, 0}, {7, 0}},
            {{-7, -8}, {-7, 8}, {7, 0}},
            {{-7, -8}, {-7, 8}, {7, -8}, {7, 8}}
    };
    private static final int[][][] SMALL_WITHOUT_OVERHEAD = {
            {{0, 0}},
            {{-8, 0}, {8, 0}},
            {{-8, -8}, {-8, 8}, {8, -8}},
            {{-8, -8}, {-8, 8}, {8, -8}, {8, 8}}
    };
    private static final int[][][] MEDIUM_WITH_OVERHEAD = {
            {{-10, 0}},
            {{-10, 0}, {10, 0}},
            {{-10, -10}, {-10, 10}, {10, 0}},
            {{-10, -10}, {-10, 10}, {10, -10}, {10, 10}}
    };
    private static final int[][][] MEDIUM_WITHOUT_OVERHEAD = {
            {{0, 0}},
            {{-11, 0}, {11, 0}},
            {{-11, -10}, {-11, 10}, {11, -10}},
            {{-11, -10}, {-11, 10}, {11, -10}, {11, 10}}
    };

    private final Client client;
    private final OverheadPlugin plugin;
    private final OverheadConfig config;

    @Inject
    public OverheadOverlay(Client client, OverheadPlugin plugin, OverheadConfig config)
    {
        this.client = client;
        this.plugin = plugin;
        this.config = config;

        setPosition(OverlayPosition.DYNAMIC);
        setMovable(false);
        setLayer(OverlayLayer.UNDER_WIDGETS);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (plugin.activePrayers.isEmpty())
        {
            return null;
        }

        Player player = client.getLocalPlayer();
        Point anchor = getAnchorPoint(player);
        if (anchor == null)
        {
            return null;
        }

        boolean hasOverhead = player.getOverheadIcon() != null;
        int x = anchor.getX();
        int y = anchor.getY() + getVerticalShift(player);

        switch (config.iconSize())
        {
            case BIG:
                drawRow(graphics, x, y - 32, hasOverhead);
                break;
            case MEDIUM:
                if (hasOverhead)
                {
                    drawGrid(graphics, x, y - 40, MEDIUM_IMAGE, MEDIUM_WITH_OVERHEAD, 3);
                }
                else
                {
                    drawGrid(graphics, x, y - 40, MEDIUM_IMAGE, MEDIUM_WITHOUT_OVERHEAD, 1);
                }
                break;
            case SMALL:
                if (hasOverhead)
                {
                    drawGrid(graphics, x, y - 30, SMALL_IMAGE, SMALL_WITH_OVERHEAD, 4);
                }
                else
                {
                    drawGrid(graphics, x, y - 30, SMALL_IMAGE, SMALL_WITHOUT_OVERHEAD, 1);
                }
                break;
        }

        return null;
    }

    /** Canvas point above the player's head, or null if it can't be projected. */
    private Point getAnchorPoint(Player player)
    {
        LocalPoint location = player.getLocalLocation();
        int groundHeight = Perspective.getFootprintTileHeight(
                client, location, client.getPlane(), player.getFootprintSize());
        int zOffset = player.getLogicalHeight() + 24;

        return Perspective.localToCanvas(client, location.getX(), location.getY(), groundHeight - zOffset);
    }

    /** Moves icons up to clear the skull icon and overhead chat text. */
    private int getVerticalShift(Player player)
    {
        int shift = 0;
        if (player.getSkullIcon() != -1)
        {
            shift -= 28;
        }
        if (player.getOverheadText() != null)
        {
            shift -= 5;
        }
        return shift;
    }

    /** Draws big icons in a horizontal row. */
    private void drawRow(Graphics2D graphics, int x, int y, boolean hasOverhead)
    {
        int count = plugin.activePrayers.size();
        int[] offsets = hasOverhead ? BIG_WITH_OVERHEAD
                : count % 2 == 0 ? BIG_EVEN_COUNT : BIG_ODD_COUNT;

        for (int i = 0; i < count; i++)
        {
            BufferedImage image = getImage(i, BIG_IMAGE);
            graphics.drawImage(image, x - image.getWidth() / 2 + offsets[i], y, null);
        }
    }

    /** Draws small or medium icons in up to two columns. */
    private void drawGrid(Graphics2D graphics, int x, int y, int imageIndex, int[][][] layouts, int xScale)
    {
        int[][] offsets = layouts[plugin.activePrayers.size() - 1];

        for (int i = 0; i < offsets.length; i++)
        {
            BufferedImage image = getImage(i, imageIndex);
            graphics.drawImage(
                    image,
                    x - image.getWidth() / 2 + offsets[i][0] * xScale,
                    y + image.getHeight() / 2 + offsets[i][1],
                    null);
        }
    }

    private BufferedImage getImage(int prayerIndex, int imageIndex)
    {
        Prayer prayer = plugin.activePrayers.get(prayerIndex);
        return plugin.prayerImages.get(prayer)[imageIndex];
    }
}