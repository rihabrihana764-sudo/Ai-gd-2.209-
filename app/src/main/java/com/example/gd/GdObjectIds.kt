package com.example.gd

/**
 * Verified Geometry Dash 2.2 object IDs used for authentic .gmd encoding,
 * decoding, and blueprint preview rendering.
 */
object GdObjectIds {
    // Solid blocks & platforms
    const val BLOCK_BASIC = 1
    const val BLOCK_GRID = 2
    const val BLOCK_SOLID_DARK = 7
    const val BLOCK_SLAB = 40
    const val BLOCK_BEVEL = 211

    // Hazards
    const val SPIKE = 8
    const val SPIKE_PIT = 9
    const val SPIKE_HALF = 39
    const val SAW_SMALL = 103
    const val SAW_LARGE = 88

    // Jump pads
    const val PAD_YELLOW = 35
    const val PAD_PINK = 140
    const val PAD_BLUE = 67
    const val PAD_RED = 1332
    const val PAD_SPIDER = 3005 // GD 2.2

    // Jump orbs
    const val ORB_YELLOW = 36
    const val ORB_PINK = 141
    const val ORB_BLUE = 84
    const val ORB_GREEN = 1022
    const val ORB_RED = 1333
    const val ORB_BLACK = 1330
    const val ORB_DASH_GREEN = 1704
    const val ORB_DASH_PINK = 1751
    const val ORB_SPIDER = 3004 // GD 2.2

    // Gamemode portals
    const val PORTAL_CUBE = 12
    const val PORTAL_SHIP = 13
    const val PORTAL_BALL = 47
    const val PORTAL_UFO = 111
    const val PORTAL_WAVE = 660
    const val PORTAL_ROBOT = 745
    const val PORTAL_SPIDER = 1331
    const val PORTAL_SWING = 1933 // GD 2.2

    // Gravity, size, mirror, dual
    const val GRAVITY_NORMAL = 10
    const val GRAVITY_FLIP = 11
    const val SIZE_NORMAL = 99
    const val SIZE_MINI = 101
    const val MIRROR_ON = 45
    const val MIRROR_OFF = 46
    const val DUAL_ON = 286
    const val DUAL_OFF = 287

    // Speed portals
    const val SPEED_05X = 200
    const val SPEED_1X = 201
    const val SPEED_2X = 202
    const val SPEED_3X = 203
    const val SPEED_4X = 1334

    // Triggers
    const val TRIGGER_COLOR = 899
    const val TRIGGER_MOVE = 901
    const val TRIGGER_PULSE = 1006

    // Collectibles & Deco
    const val USER_COIN = 1329
    const val DECO_GLOW_PILLAR = 503
    const val DECO_NEON_LINE = 1764
    const val DECO_STAR = 1766

    val solidBlockIds = setOf(BLOCK_BASIC, BLOCK_GRID, BLOCK_SOLID_DARK, BLOCK_BEVEL, 5, 6, 467, 468, 469)
    val slabIds = setOf(BLOCK_SLAB, 41, 42, 43)
    val spikeIds = setOf(SPIKE, SPIKE_PIT, 103, 144, 145, 205, 1705)
    val halfSpikeIds = setOf(SPIKE_HALF, 216, 217, 218)
    val sawIds = setOf(SAW_SMALL, SAW_LARGE, 89, 98, 183, 184, 185, 186, 187, 188)
    val padIds = setOf(PAD_YELLOW, PAD_PINK, PAD_BLUE, PAD_RED, PAD_SPIDER)
    val orbIds = setOf(
        ORB_YELLOW, ORB_PINK, ORB_BLUE, ORB_GREEN, ORB_RED, ORB_BLACK,
        ORB_DASH_GREEN, ORB_DASH_PINK, ORB_SPIDER
    )
    val modePortalIds = setOf(
        PORTAL_CUBE, PORTAL_SHIP, PORTAL_BALL, PORTAL_UFO,
        PORTAL_WAVE, PORTAL_ROBOT, PORTAL_SPIDER, PORTAL_SWING
    )
    val speedPortalIds = setOf(SPEED_05X, SPEED_1X, SPEED_2X, SPEED_3X, SPEED_4X)
    val gravityPortalIds = setOf(GRAVITY_NORMAL, GRAVITY_FLIP)
    val triggerIds = setOf(TRIGGER_COLOR, TRIGGER_MOVE, TRIGGER_PULSE)
    val decoIds = setOf(DECO_GLOW_PILLAR, DECO_NEON_LINE, DECO_STAR)
}
