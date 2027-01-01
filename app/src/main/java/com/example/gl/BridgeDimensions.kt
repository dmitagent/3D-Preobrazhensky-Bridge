package com.example.gl

/**
 * Exact architectural & engineering coordinate system (1 unit = 1 meter)
 * for the Preobrazhensky Bridge across the New Dnieper in Zaporizhzhia (1949–1952).
 *
 * All structural builders (piers, parabolic ribs, spandrel columns, decks, viaducts,
 * traffic tracks, lamps, catenary, and 3D hotspot pins) reference these single-source constants
 * so every joint meets flush with zero gaps or misalignments.
 */
object BridgeDimensions {
    // 4 monumental reinforced-concrete parabolic river arches
    const val ARCH_COUNT = 4
    const val SPAN_LENGTH = 116.0f // center-to-center pier spacing
    val PIER_XS = floatArrayOf(-232f, -116f, 0f, 116f, 232f)

    // Approach viaducts extending from shore abutments into Khortytsia & Left Bank
    const val APPROACH_SPAN = 30.0f
    const val APPROACH_COUNT_PER_SIDE = 2
    const val BRIDGE_WEST_END = -232f - APPROACH_SPAN * APPROACH_COUNT_PER_SIDE - 14f // -306 m (Khortytsia)
    const val BRIDGE_EAST_END = 232f + APPROACH_SPAN * APPROACH_COUNT_PER_SIDE + 14f  // +306 m (Left Bank)
    const val TOTAL_LENGTH_DISPLAY_M = 560

    // Elevations (Y = 0 is New Dnieper water surface)
    const val WATER_Y = 0.0f
    const val RIVERBED_Y = -12.0f
    const val PIER_CUTWATER_TOP_Y = 5.4f
    const val ARCH_SPRINGING_Y = 5.2f
    const val ARCH_CROWN_INTRADOS_Y = 34.4f
    const val ARCH_RISE = ARCH_CROWN_INTRADOS_Y - ARCH_SPRINGING_Y // 29.2 m soaring arch rise

    // Twin parallel reinforced-concrete parabolic arch ribs
    const val RIB_Z_OFFSET = 5.7f
    const val RIB_WIDTH_Z = 2.6f // close to real ~2.0–2.6 m monumental concrete ribs
    const val RIB_THICKNESS_CROWN = 2.15f
    const val RIB_THICKNESS_SPRING = 3.45f

    // Lower deck: Highway (8 m carriageway + 2.2 m sidewalks each side)
    const val ROAD_GIRDER_BOTTOM_Y = 36.2f
    const val ROAD_SURFACE_Y = 38.2f
    const val ROAD_CARRIAGEWAY_HALF_Z = 4.2f
    const val SIDEWALK_OUTER_HALF_Z = 7.45f
    const val RAILING_HEIGHT = 1.25f

    // Upper deck: Double-track electrified railway
    const val RAIL_GIRDER_BOTTOM_Y = 48.2f
    const val RAIL_BED_Y = 51.0f
    const val RAIL_DECK_HALF_Z = 6.95f
    const val TRACK_Z_OFFSET = 2.45f
    const val TRACK_GAUGE_HALF = 0.76f
    const val RAIL_TOP_Y = RAIL_BED_Y + 0.55f

    // Catenary electrification portals
    const val CATENARY_PORTAL_TOP_Y = 59.8f
    const val CATENARY_WIRE_Y = 57.6f

    // Pier dimensions
    const val PIER_HALF_X = 4.6f
    const val PIER_BASE_HALF_X = 6.3f
    const val PIER_HALF_Z = 7.5f
    const val PIER_CUTWATER_HALF_Z = 12.2f

    // Clear parabolic arch inner height given local distance u in [-1, 1] across span
    fun archIntradosY(u: Float): Float = ARCH_CROWN_INTRADOS_Y - ARCH_RISE * u * u

    fun archThickness(u: Float): Float =
        GlMath.lerp(RIB_THICKNESS_CROWN, RIB_THICKNESS_SPRING, u * u)

    fun archExtradosY(u: Float): Float = archIntradosY(u) + archThickness(u)

    fun archCenterY(u: Float): Float = archIntradosY(u) + archThickness(u) * 0.5f

    // Compute approximate structural stress ratio (0.15..1.0) on an arch rib:
    // peak compression occurs at springing joints and crown under heavy bending!
    fun archStressFactor(u: Float): Float {
        val absU = kotlin.math.abs(u)
        val springPeak = GlMath.smoothStep(0.45f, 1.0f, absU) * 0.95f
        val crownLoad = (1f - absU) * 0.48f
        return GlMath.clamp(0.28f + kotlin.math.max(springPeak, crownLoad), 0.2f, 1.0f)
    }

    // Half clear span between inner faces of adjacent piers
    const val ARCH_HALF_SPAN_CLEAR = SPAN_LENGTH * 0.5f - PIER_HALF_X // 53.4 m
}
